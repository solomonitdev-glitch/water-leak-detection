# Task 000 verification record

Date: 2026-10-29, Africa/Nairobi. Documentation only, branch `work`. Full OpenAPI conformance validation and official artifact verification have now been performed in addition to the original offline checker. No product application or build was generated or tested. Support/compatibility evidence remains partly BLOCKED; see the [dependency ledger](dependencies.md).

## Connectivity

The initial default-sandbox `git ls-remote origin HEAD` returned exit 128 with a proxy connection failure. An internal proxy socket check returned `EPERM`; repeating the Git request through supported approved execution outside the command sandbox succeeded at `1e0a0df36c7760153a58b9538dd56792680c6c66`. This corrects the earlier proxy-outage diagnosis. The published environment restored branch `work` at `2b40f02` with a clean checkout.

Inherited proxy/credentials/CA trust remained unchanged and TLS verification enabled. Official Maven Central, npm and PyPI requests succeeded through approved network execution; separate required documentation-host and GitHub API requests returned CONNECT 403. Those denied requests were not bypassed. Narrow domain additions are saved in the current environment draft; they are not an applied/published runtime policy. GitHub CLI's failed authentication-status check while API access is denied does not prove a proxy-backed credential is missing or invalid. No new token was requested.

Remote delivery: `git push --set-upstream origin work` succeeded, retaining both Task 000 documentation commits on the remote working branch. The subsequent approved `gh pr create --repo solomonitdev-glitch/water-leak-detection --base main --head work --draft --body-file ...` exited 1 with `Post "https://api.github.com/graphql": Forbidden`. No PR was created or merged; retry only after supported API policy/access changes. The PR description is preserved outside the checkout.

## Full OpenAPI conformance: PASS

Compatible tooling: Python **3.12.14**, **openapi-spec-validator 0.7.2**, **openapi-schema-validator 0.6.3**, PyYAML **6.0.3**, jsonschema **4.26.0**. The isolated validator environment is outside the checkout; no product dependency declarations or lockfiles were created. The official [PyPI release](https://pypi.org/project/openapi-spec-validator/0.7.2/) was installed over verified TLS; downloaded validator wheel SHA256: `4bbdc0894ec85f1d1bea1d6d9c8b2c3c8d7ccaa13577ef40da9c006c9fd0eb60`.

From `/workspace/water-leak-detection`:

```sh
python3 -m venv /tmp/task000-openapi-venv
/tmp/task000-openapi-venv/bin/python -m pip install --index-url https://pypi.org/simple openapi-spec-validator==0.7.2
/tmp/task000-openapi-venv/bin/python -m openapi_spec_validator docs/05-api.yaml
```

Use the supported execution-approval mechanism for the pip network command if sandbox networking is restricted; preserve inherited proxy/CA verification and never bypass a denied approval. Installation succeeded; the final command exited **0**, printing `docs/05-api.yaml: OK`. This validates the entire OpenAPI 3.0.3 document, not only YAML or translated component schemas. The original contract required no structural fix to pass.

Five referenced examples were also validated directly using OpenAPI 3.0 schema semantics, including its nullable rules, rather than only a Draft 4 translation. Five negative telemetry examples were rejected as expected. Reproduce using the validator environment's Python:

```python
from pathlib import Path
import copy, yaml
from openapi_schema_validator import OAS30Validator
from referencing import Registry, Resource
from referencing.jsonschema import DRAFT4
spec = yaml.safe_load(Path('docs/05-api.yaml').read_text())
registry = Registry().with_resource(
    'urn:water-leak:task000', Resource.from_contents(spec, default_specification=DRAFT4))
def validator(name):
    return OAS30Validator(
        {'$ref': 'urn:water-leak:task000#/components/schemas/' + name},
        registry=registry, format_checker=OAS30Validator.FORMAT_CHECKER)
for example, name in [('PairedInterval', 'TelemetryBatch'), ('Committed', 'BatchResult'),
                      ('ExactRetry', 'BatchResult'), ('Conflict', 'Problem'),
                      ('InvalidInterval', 'Problem')]:
    validator(name).validate(spec['components']['examples'][example]['value'])
for mutate in [lambda x: x.update(schemaVersion=2), lambda x: x.update(samples=[]),
               lambda x: x['samples'][0].update(inletEndCount=9007199254740992),
               lambda x: x['samples'][0].update(sequence=0.5),
               lambda x: x.update(unrecognised=True)]:
    value = copy.deepcopy(spec['components']['examples']['PairedInterval']['value'])
    mutate(value)
    assert list(validator('TelemetryBatch').iter_errors(value))
print('PASS: 5 OpenAPI-native examples; 5 negative fixtures rejected.')
```

## Reproduce offline document checks

From `/workspace/water-leak-detection`, run this Python snippet (requires already available PyYAML and jsonschema). Schema translation uses JSON Schema Draft 4 with OpenAPI nullable handling; this is explicitly narrower than full OpenAPI validation. Negative fixtures exercise schema bounds only; semantic cross-field rules need future service tests.

```python
from pathlib import Path
from decimal import Decimal
import re, yaml, jsonschema
r=Path('/workspace/water-leak-detection')
class UniqueLoader(yaml.SafeLoader): pass
def mapping(loader,node,deep=False):
 out={}
 for k,v in node.value:
  key=loader.construct_object(k,deep=deep)
  assert key not in out, f'Duplicate YAML key {key}'
  out[key]=loader.construct_object(v,deep=deep)
 return out
UniqueLoader.add_constructor(yaml.resolver.BaseResolver.DEFAULT_MAPPING_TAG,mapping)
d=yaml.load((r/'docs/05-api.yaml').read_text(),Loader=UniqueLoader)
assert d['openapi']=='3.0.3'
refs=[]
def walk(x):
 if isinstance(x,dict):
  if '$ref' in x:
   target=d
   assert x['$ref'].startswith('#/'), x['$ref']
   for part in x['$ref'][2:].split('/'): target=target[part.replace('~1','/').replace('~0','~')]
   refs.append(x['$ref'])
  for v in x.values(): walk(v)
 elif isinstance(x,list):
  for v in x: walk(v)
walk(d)
def convert(x):
 if isinstance(x,list):return [convert(v) for v in x]
 if not isinstance(x,dict):return x
 o={k:convert(v) for k,v in x.items() if k not in ['nullable','example','discriminator','xml','externalDocs']}
 if '$ref' in o:o['$ref']=o['$ref'].replace('#/components/schemas/','#/definitions/')
 if x.get('nullable'):
  assert 'type' in o, 'nullable must have explicit type'
  o['type']=[o['type'],'null']
 return o
definitions=convert(d['components']['schemas'])
for name,schema in definitions.items():
 jsonschema.Draft4Validator.check_schema(schema)
 def required_check(x):
  if isinstance(x,dict):
   if x.get('type')=='object' or x.get('type')==['object','null']:
    assert set(x.get('required',[])) <= set(x.get('properties',{})), name
   for v in x.values():required_check(v)
  elif isinstance(x,list):
   for v in x:required_check(v)
 required_check(schema)
count_examples=0
for en,sn in [('PairedInterval','TelemetryBatch'),('Committed','BatchResult'),('ExactRetry','BatchResult'),('Conflict','Problem'),('InvalidInterval','Problem')]:
 schema={'$ref':'#/definitions/'+sn,'definitions':definitions}
 jsonschema.Draft4Validator(schema,format_checker=jsonschema.FormatChecker()).validate(d['components']['examples'][en]['value'])
 count_examples+=1
# Negative schema fixtures prove numeric/batch bounds rather than merely parse examples.
import copy
for mutate in [lambda x:x.update(schemaVersion=2),lambda x:x.update(samples=[]),lambda x:x['samples'][0].update(inletEndCount=9007199254740992),lambda x:x['samples'][0].update(sequence=0.5),lambda x:x.update(unrecognised=True)]:
 value=copy.deepcopy(d['components']['examples']['PairedInterval']['value']);mutate(value)
 assert list(jsonschema.Draft4Validator({'$ref':'#/definitions/TelemetryBatch','definitions':definitions}).iter_errors(value))
ops=[]
for path,methods in d['paths'].items():
 for method,op in methods.items():
  ops.append(op['operationId'])
  ps=[]
  for p in op.get('parameters',[]):
   if '$ref' in p:p=d['components']['parameters'][p['$ref'].rsplit('/',1)[1]]
   ps.append(p)
  assert len({(p['name'],p['in']) for p in ps})==len(ps)
  assert set(re.findall(r'{([^}]+)}',path))=={p['name'] for p in ps if p['in']=='path'}
  if path.startswith('/api/v1/admin/') or path.endswith('/active-source'):assert op['x-roles']==['ADMIN']
  if method in ['post','put','patch','delete'] and path!='/api/v1/telemetry/batches':assert any(p['name']=='X-CSRF-TOKEN' for p in ps)
  assert 'responses' in op
assert len(ops)==len(set(ops))
links=0; missing=[]
for f in r.rglob('*.md'):
 data=re.sub(r'```.*?```','',f.read_text(),flags=re.S)
 for target in re.findall(r'\[[^\]]*\]\(([^)]+)\)',data):
  if re.match(r'[A-Za-z][A-Za-z0-9+.-]*:',target) or target.startswith('#'):continue
  links+=1
  if not (f.parent/target.split('#')[0]).is_file():missing.append((str(f.relative_to(r)),target))
assert not missing,missing
actual={str(f.relative_to(r)) for f in r.rglob('*') if f.is_file() and '.git' not in f.relative_to(r).parts}
maptext=(r/'docs/file-map.md').read_text()
assert all('`'+f+'`' in maptext for f in actual), sorted(f for f in actual if '`'+f+'`' not in maptext)
plan=(r/'docs/08-test-plan.md').read_text()
assert all(f'FR-{i:02}' in plan for i in range(1,17))
assert all(f'NFR-{i:02}' in plan for i in range(1,8))
assert Decimal(45)/Decimal(450)==Decimal('0.1')
assert Decimal(60000)*Decimal('0.1')/Decimal(1000)==6
assert Decimal(60000)*Decimal('0.7')/Decimal(4000)==Decimal('10.5')
print(f'PASS: strict YAML parse; {len(refs)} local OpenAPI references; {len(definitions)} Draft-4-translated schema checks; {count_examples} example validations; 5 negative schema fixtures; {len(ops)} unique operations/role/CSRF/path checks; {links} local Markdown links; {len(actual)} file-map entries; FR-01..16/NFR-01..07 traceability; 3 arithmetic fixtures.')
print('LIMIT: this offline checker is additional to full OpenAPI validation; service-only cross-field/timing/transaction semantics reviewed manually, not executed.')
```

## Executed results

- Strict duplicate-key YAML parse: PASS.
- Local OpenAPI references: 351 resolved; 45 translated Draft 4 schemas checked.
- Five request/response/error examples validated; five negative schema fixtures rejected as expected.
- Thirty-five unique operations checked for path parameters, admin roles and browser mutation CSRF.
- Local Markdown links and all 22 file-map entries checked dynamically; current counts are reported by the reproduced checker, rather than assumed from the original pass.
- FR-01–16 and NFR-01–07 have planned acceptance mappings; three arithmetic fixtures passed.
- `git diff --check`: PASS. Changes contain documentation only; original agent instructions, task 000, accepted ADR and .gitignore unchanged.
- Full OpenAPI 3.0.3 conformance validation: **PASS**, exit 0 with openapi-spec-validator 0.7.2; five examples also pass native OAS30 schema checks and five invalid fixtures are rejected.
- Online dependency evidence: **PARTIAL**. Exact browser pins/signatures/integrity and backend/JDK artifact observations verified; support/compatibility and MySQL patch evidence remains **BLOCKED by destination policy**, as detailed in the ledger.
- Documentation correction: Chart's raw ESM entry requires dependency resolution; specify its official local UMD bundle before app ES modules and STOMP's entire esm6 tree. No UI code generated.
- Application tests: **NOT RUN**, because no executable application exists.

## Manual contract review

Reviewed roles and CSRF across requirements/UI/API; registered source isolation; counter/sequence bounds and neighbour continuity; exact-retry versus conflict and atomic rollback; acquisition versus receipt and backlog; whole-interval coverage, null unknown totals and signed/duration-weighted arithmetic; complete-window trigger/recovery equality and restart rules; immutable config provenance; durable notification_jobs and independent acknowledgement. The historical blueprint is labelled superseded and its unverified Boot assertion is not copied as an approved version.

No application, integration, UI, hardware, performance or live-provider tests were run. Planned tests remain PLANNED. Full OpenAPI conformance is now validated; this does not prove service-only cross-field rules, real authentication, transactions or runtime compatibility. Task 000 remains acceptance-incomplete until the remaining official dependency support/compatibility evidence is verified. No merge or Task 001 implementation is authorised by this work.

