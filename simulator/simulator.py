#!/usr/bin/env python3
"""Deterministic paired pulse sender. Uses only the public device API, never MySQL.

K=450 and thresholds are SYNTHETIC demonstration settings, not physical calibration.
"""
import argparse
import datetime as dt
import json
import os
import random
import time
import urllib.error
import urllib.parse
import urllib.request
import uuid
from dataclasses import dataclass, field


def utc(milliseconds):
    return dt.datetime.fromtimestamp(milliseconds / 1000, dt.timezone.utc).isoformat(timespec='milliseconds').replace('+00:00', 'Z')


@dataclass
class CounterSource:
    device: str
    seed: int
    boot: str = field(default_factory=lambda: str(uuid.uuid4()))
    sequence: int = 0
    inlet: int = 0
    outlet: int = 0

    def sample(self, end, loss=False):
        # Stable counts make volume and alarm evidence independently reproducible.
        rng = random.Random(self.seed + self.sequence)
        inlet = 45 + rng.choice([0, 0, 0, 1, -1])
        outlet = 30 if loss else inlet
        s = dict(sequence=self.sequence, intervalStartMs=self.sequence*1000,
                 intervalEndMs=(self.sequence+1)*1000, inletStartCount=self.inlet,
                 inletEndCount=self.inlet+inlet, outletStartCount=self.outlet,
                 outletEndCount=self.outlet+outlet, deviceTime=utc(end),
                 clockSynchronized=True, clockUncertaintyMs=100)
        self.sequence += 1
        self.inlet += inlet
        self.outlet += outlet
        return s

    def batch(self, samples, mode='LIVE'):
        return dict(schemaVersion=1, deviceId=self.device, bootId=self.boot,
                    sourceType='SIMULATOR', deliveryMode=mode, samples=samples)


def send(base, key, batch):
    data = json.dumps(batch, separators=(',', ':')).encode()
    request = urllib.request.Request(base.rstrip('/')+'/api/v1/telemetry/batches', data=data,
                                     headers={'Content-Type':'application/json', 'Authorization':'Bearer '+key})
    for attempt in range(5):
        try:
            with urllib.request.urlopen(request, timeout=8) as response:
                return json.load(response)
        except urllib.error.HTTPError as error:
            if error.code not in (429, 500, 502, 503, 504):
                raise RuntimeError(f'API rejected batch: HTTP {error.code}; inspect device/source/interval configuration') from None
        except (urllib.error.URLError, TimeoutError):
            pass
        if attempt < 4:
            time.sleep(min(8, 2**attempt))
    raise RuntimeError('Batch not acknowledged after five exact retries; stop and investigate. No key is logged.')


def run(args):
    key = os.environ.get('DEVICE_SECRET')
    if not key:
        raise SystemExit('Set DEVICE_SECRET privately; do not put credentials in command arguments.')
    parsed = urllib.parse.urlparse(args.base_url)
    if parsed.scheme not in ('http', 'https') or not parsed.hostname:
        raise SystemExit('Valid API base URL required')
    if parsed.scheme == 'http' and parsed.hostname not in ('127.0.0.1', 'localhost', '::1'):
        raise SystemExit('Use HTTPS for non-loopback device traffic')
    source = CounterSource(args.device_id, args.seed)
    started = time.monotonic()
    wall = int(time.time()*1000)-250
    pending = []
    print(f'SIMULATOR {args.device_id}: {args.scenario}; synthetic K=450, 1 Hz, seed={args.seed}')
    for index in range(args.duration):
        time.sleep(max(0, started+index+1-time.monotonic()))
        if args.scenario == 'reboot' and index == args.duration//2:
            source = CounterSource(args.device_id, args.seed+1)
        loss = args.scenario == 'loss' and index >= 15 or args.scenario == 'recovery' and 15 <= index < 40 or args.scenario == 'transient' and 15 <= index < 18
        sample = source.sample(wall+(index+1)*1000, loss)
        if args.scenario == 'gap' and 15 <= index < 20:
            continue
        if args.scenario == 'offline' and 15 <= index < 30:
            pending.append(sample)
            continue
        if pending:
            result = send(args.base_url, key, source.batch(pending, 'BACKLOG'))
            print('Buffered diagnostics:', result)
            pending.clear()
        batch = source.batch([sample], 'BACKLOG' if args.scenario == 'backlog' else 'LIVE')
        result = send(args.base_url, key, batch)
        print('sequence', sample['sequence'], result)
        if args.scenario == 'retry' and index % 5 == 0:
            retry = send(args.base_url, key, batch)
            if retry['acceptedCount'] != 0 or retry['duplicateCount'] != 1:
                raise RuntimeError('Exact retry violated idempotency')
    print('Scenario complete. Review source labels, coverage, alert condition and notification jobs separately.')


if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--base-url', default='http://127.0.0.1:8080')
    parser.add_argument('--device-id', required=True)
    parser.add_argument('--scenario', choices=['normal','loss','recovery','transient','offline','gap','retry','reboot','backlog'], default='normal')
    parser.add_argument('--duration', type=int, default=65)
    parser.add_argument('--seed', type=int, default=7)
    args = parser.parse_args()
    if not 1 <= args.duration <= 3600:
        parser.error('duration must be 1..3600 seconds')
    try:
        run(args)
    except (RuntimeError, KeyboardInterrupt) as error:
        raise SystemExit(str(error)) from None
