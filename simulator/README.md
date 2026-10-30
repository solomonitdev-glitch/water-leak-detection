# Paired flow simulator

Register a SIMULATOR device with validated host UTC, append synthetic inlet/outlet factors (450 pulses/L) and a synthetic detection configuration, then activate that device. Wait until the future effective settings apply. Device keys belong in a private process environment.

Unix: `read -rs DEVICE_SECRET; export DEVICE_SECRET; echo`. PowerShell: `$env:DEVICE_SECRET = [System.Net.NetworkCredential]::new('', (Read-Host 'Device key' -AsSecureString)).Password`.

Run `python simulator/simulator.py --device-id lab-simulator --scenario recovery --duration 65 --seed 7` from the repository root. No package installation is required. It posts 1 Hz acquisition intervals through the same authenticated API intended for firmware. Run `python -m unittest discover -s simulator` for deterministic counter tests.

| Scenario | Expected evidence with documented synthetic defaults |
| --- | --- |
| normal | Equal paired flow; no suspected-loss episode |
| loss | Imbalance begins after 15 seconds; sustained evidence opens one episode |
| recovery | Loss from seconds 15–39, then matching flow; fresh recovery closes it |
| transient | Three imbalanced intervals; insufficient persistence to open an episode |
| offline | Stops live submission for 15 seconds; buffered data returns as BACKLOG and cannot repair live alert evidence |
| gap | Omits five acquisitions; next standalone measurement starts fresh detection evidence |
| retry | Resends exact batches; accepted count is zero for retries |
| reboot | Changes boot ID and resets counters halfway; requires fresh stabilisation |
| backlog | Every sample historical; no live trigger/recovery |

A failed five-attempt submission stops instead of silently losing a sample or claiming success. Restarting the process creates a new boot; this simulator is not a durable firmware spool. Network failures can make later acquisition delivery historical. Synthetic results do not establish physical sensor accuracy. The `--duration` limit is 3600 seconds per run.
