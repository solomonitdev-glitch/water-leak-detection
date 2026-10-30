#!/usr/bin/env python3
"""Documentation/asset drift check. Requires the optional PyYAML developer tool."""
import hashlib
import json
import pathlib
import re
import urllib.parse
import yaml

root=pathlib.Path(__file__).resolve().parents[1]
source=yaml.safe_load((root/'docs/05-api.yaml').read_text())
assert source['components']['schemas']==json.loads((root/'src/main/resources/contracts.json').read_text()),'Regenerate contracts.json from the OpenAPI schemas'
vendor=root/'src/main/resources/static/assets/vendor'
for line in (vendor/'SHA256SUMS').read_text().splitlines():
    digest,path=line.split('  ',1)
    assert hashlib.sha256((vendor/path).read_bytes()).hexdigest()==digest,path
broken=[];count=0;files=0
for p in root.rglob('*.md'):
    if any(part in ('target','.git') for part in p.relative_to(root).parts) or vendor in p.parents:continue
    files+=1
    for target in re.findall(r'(?<!!)\[[^\]]*\]\(([^)]+)\)',re.sub(r'```.*?```','',p.read_text(),flags=re.S)):
        u=urllib.parse.urlsplit(target)
        if not u.scheme and u.path:
            count+=1
            if not (p.parent/urllib.parse.unquote(u.path)).exists():broken.append(str(p.relative_to(root))+': '+target)
assert not broken,broken
print(f'Contract metadata, browser asset hashes, {files} Markdown files and {count} local links PASS')
