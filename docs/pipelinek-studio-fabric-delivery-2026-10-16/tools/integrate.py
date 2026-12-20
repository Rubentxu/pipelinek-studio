#!/usr/bin/env python3
"""Safe, additive overlay installer. No git mutation beyond local content copy; no push/release.

Dry-run default; --apply only when target git working trees are clean and reference docs exist.
Preserves original roadmaps and adds one idempotent pointer below H1. No destructive overwrite.
"""
import argparse
import hashlib
import os
import subprocess
from pathlib import Path

PACKAGE = Path(__file__).resolve().parent.parent
OVERLAYS = PACKAGE / 'overlays'
POINTERS = {
    'pipelinek-studio': ('docs/04-roadmap/FABRIC_EXECUTION_DELTA_2026-10-16.md',
        '> **DELTA DE INTEGRACIÓN FABRIC (F0–F4):** [Plan ejecutable Studio → Fabric gRPC](docs/04-roadmap/FABRIC_EXECUTION_DELTA_2026-10-16.md). Complementa R0–R6; este ROADMAP conserva autoridad única.'),
    'pipelinek-fabric': ('docs/studio-bridge/ROADMAP_STUDIO_CONSUMER_DELTA.md',
        '> **DELTA DE CONSUMIDOR STUDIO (F0–F4):** [Extensión gRPC sin alterar J0–J8/B1](docs/studio-bridge/ROADMAP_STUDIO_CONSUMER_DELTA.md). Jenkins primero; este ROADMAP conserva autoridad única.'),
}
REQUIRED = {
    'pipelinek-studio': [
        'ROADMAP.md','docs/01-architecture/ARCHITECTURE.md',
        'docs/02-specifications/INTEROPERABILITY_AND_VERSIONING.md',
        'docs/03-adrs/ADR-002-single-runtime-runner.md',
        'docs/06-operations/RELEASE_AND_INTEGRATION_PROTOCOL.md'],
    'pipelinek-fabric': [
        'ROADMAP.md',
        'docs/fabric-coordinated-evolution/coordination/INTERFACE_CONTRACT.md',
        'docs/fabric-coordinated-evolution/coordination/PAIR_RELEASE_FLOW.md',
        'adapters/control-api/proto/src/main/proto/fabric_control.proto'],
}

def git(root, *args):
    return subprocess.check_output(['git','-C',str(root),*args],text=True).strip()

def marker_update(current, pointer):
    if pointer in current: return current
    lines=current.splitlines(keepends=True)
    if not lines or not lines[0].startswith('# ROADMAP'):
        raise RuntimeError('ROADMAP.md does not begin with # ROADMAP: inspect manually')
    return lines[0] + '\n' + pointer + '\n\n' + ''.join(lines[1:])

def plan_one(name, destination, apply):
    src=OVERLAYS/name
    if not src.is_dir(): raise RuntimeError('Missing package overlay: '+str(src))
    if not destination.is_dir(): raise RuntimeError('Missing repository directory: '+str(destination))
    if git(destination,'rev-parse','--show-toplevel') != str(destination.resolve()):
        raise RuntimeError('Target must be exact Git repo root: '+str(destination))
    for rel in REQUIRED[name]:
        if not (destination/rel).is_file(): raise RuntimeError(f'{name} missing reference: {rel}')
    if apply and git(destination,'status','--porcelain'):
        raise RuntimeError(f'{name} has uncommitted changes. Review/stash/commit them before --apply.')
    files=sorted(x for x in src.rglob('*') if x.is_file())
    for p in files:
        rel=p.relative_to(src)
        target=destination/rel
        if target.exists() and target.read_bytes()!=p.read_bytes():
            raise RuntimeError(f'Would overwrite existing file: {target}')
    roadmap=destination/'ROADMAP.md'
    new_roadmap=marker_update(roadmap.read_text(encoding='utf-8'),POINTERS[name][1])
    print(f'{name}: {len(files)} additive docs; ROADMAP pointer: '+('already present' if roadmap.read_text(encoding='utf-8')==new_roadmap else 'add'))
    for p in files:
        rel=p.relative_to(src); target=destination/rel
        print(('SAME' if target.exists() else 'ADD')+' '+str(target))
    if apply:
        for p in files:
            target=destination/p.relative_to(src)
            target.parent.mkdir(parents=True,exist_ok=True)
            if not target.exists(): target.write_bytes(p.read_bytes())
        if roadmap.read_text(encoding='utf-8')!=new_roadmap:
            temp=roadmap.with_name('.ROADMAP.fabric-overlay.tmp')
            temp.write_text(new_roadmap,encoding='utf-8')
            os.replace(temp,roadmap)
        print(f'APPLIED: {name}; review git diff and commit consciously. No git push/tag/release was executed.')

def main():
    a=argparse.ArgumentParser(description=__doc__)
    a.add_argument('--studio',type=Path,required=True)
    a.add_argument('--fabric',type=Path,required=True)
    a.add_argument('--apply',action='store_true',help='Write new files and add roadmap pointers; dry-run by default')
    args=a.parse_args()
    targets={'pipelinek-studio':args.studio.expanduser().resolve(), 'pipelinek-fabric':args.fabric.expanduser().resolve()}
    # Preflight *both* before writing either: no half-copy from a known bad target.
    for name,dst in targets.items():
        src=OVERLAYS/name
        if not src.is_dir() or not dst.is_dir(): raise RuntimeError(f'Missing directory: {name}: {dst}')
        if git(dst,'rev-parse','--show-toplevel')!=str(dst): raise RuntimeError(f'Not repo root: {dst}')
        for rel in REQUIRED[name]:
            if not (dst/rel).is_file(): raise RuntimeError(f'Missing ref in {name}: {rel}')
        for p in src.rglob('*'):
            if p.is_file():
                t=dst/p.relative_to(src)
                if t.exists() and t.read_bytes()!=p.read_bytes(): raise RuntimeError(f'Collision: {t}')
        marker_update((dst/'ROADMAP.md').read_text(encoding='utf-8'), POINTERS[name][1])
        if args.apply and git(dst,'status','--porcelain'):
            raise RuntimeError(f'Dirty worktree {dst}; --apply aborted')
    for name,dst in targets.items(): plan_one(name,dst,args.apply)
    if not args.apply: print('DRY RUN complete. Add --apply after review; no files changed.')

if __name__=='__main__': main()
