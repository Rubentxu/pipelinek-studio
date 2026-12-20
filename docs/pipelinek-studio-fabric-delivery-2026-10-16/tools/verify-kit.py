#!/usr/bin/env python3
"""Offline structural validation of delivered ZIP source; not product or test certification."""
from pathlib import Path
from collections import Counter
import hashlib
r=Path(__file__).resolve().parent.parent
files=[p for p in r.rglob('*') if p.is_file() and p.name!='MANIFEST.json']
assert (r/'README.md').exists()
for name in ['pipelinek-studio','pipelinek-fabric']:
    assert (r/'overlays'/name).is_dir()
for f in files:
    assert f.stat().st_size>0, f
    assert b'\r\n' not in f.read_bytes(), f
print(f'KIT STRUCTURE OK: {len(files)} nonempty files; SHA256 digest list:')
for f in sorted(files):
    print(hashlib.sha256(f.read_bytes()).hexdigest()[:16],f.relative_to(r))
print('NOTE: this checks only package structure; no Studio/Fabric/PK gates were executed.')
