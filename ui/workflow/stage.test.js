// @vitest-environment node
import { execFileSync } from 'node:child_process';
import fs from 'node:fs';
import os from 'node:os';
import path from 'node:path';
import process from 'node:process';
import { afterEach, beforeEach, describe, expect, it } from 'vitest';
import { PACKAGES, packageVersion, stage } from './stage.js';

const SCRIPT = path.resolve(import.meta.dirname, 'stage.js');

/** The directory of one test, with both packages as the build collects them. */
let directory;

/**
 * @param {string} name the directory of a package
 * @returns {Record<string, any>} its manifest, as it is on the disk
 */
function manifestOf(name) {
  return JSON.parse(fs.readFileSync(path.join(directory, name, 'package.json'), 'utf8'));
}

/**
 * @param {string} name the directory of a package
 * @param {Record<string, unknown>} manifest its manifest
 * @param {string[]} files the files it has built
 */
function collect(name, manifest, files) {
  for (const file of ['package.json', ...files]) {
    fs.mkdirSync(path.dirname(path.join(directory, name, file)), { recursive: true });
    fs.writeFileSync(path.join(directory, name, file), '');
  }
  fs.writeFileSync(path.join(directory, name, 'package.json'), JSON.stringify(manifest));
}

beforeEach(() => {
  directory = fs.mkdtempSync(path.join(os.tmpdir(), 'stage-'));
  collect(
    'ui-base',
    {
      name: '@cuioss/ui-base',
      version: '0.0.1',
      exports: { '.': { types: './dist/types/index.d.ts', svelte: './dist/src/index.js' } },
      peerDependencies: { svelte: '^5.29.0' },
    },
    ['dist/types/index.d.ts', 'dist/src/index.js'],
  );
  collect(
    'workflow-ui',
    {
      name: '@cuioss/workflow-ui',
      version: '0.0.1',
      exports: {
        './viewer': {
          types: './dist/types/viewer/index.d.ts',
          svelte: './dist/src/viewer/index.js',
        },
        './messages/*': './dist/src/contract/messages/*.json',
      },
      peerDependencies: { svelte: '^5.29.0', '@cuioss/ui-base': '^0.0.1' },
    },
    [
      'dist/types/viewer/index.d.ts',
      'dist/src/viewer/index.js',
      'dist/src/contract/messages/en.json',
    ],
  );
});

afterEach(() => {
  fs.rmSync(directory, { recursive: true, force: true });
});

describe('the version of a package', () => {
  it.each([
    ['0.1.0-SNAPSHOT', '0.1.0'],
    ['0.1.0', '0.1.0'],
    ['2.10.3-SNAPSHOT', '2.10.3'],
    ['1.0.0-rc.1', '1.0.0-rc.1'],
    ['1.0.0-rc-1.x+build.01', '1.0.0-rc-1.x+build.01'],
    ['10.0.0+7', '10.0.0+7'],
  ])('of the Maven version %s is %s', (version, released) => {
    expect(packageVersion(version)).toBe(released);
  });

  it.each([
    '',
    '1.0',
    'SNAPSHOT',
    '${project.version}',
    '1.0.0 ',
    '1.0.0-rc..1',
    '1.0.0-',
    '1.0.0+',
    '1.0.0-rc.01',
    '01.0.0',
    '1.0.0+a..b',
    '1.0.0-rc_1',
  ])('is refused for "%s", which no package can carry', (version) => {
    expect(() => packageVersion(version)).toThrow(/no version a package can carry/);
  });
});

describe('staging the collected packages', () => {
  it('gives both the version of the Maven module, whatever their sources say', () => {
    expect(stage(directory, '0.2.0-SNAPSHOT')).toBe('0.2.0');

    expect(manifestOf('ui-base').version).toBe('0.2.0');
    expect(manifestOf('workflow-ui').version).toBe('0.2.0');
  });

  it('lets the viewer need exactly the base it was built with, and leaves every other peer', () => {
    stage(directory, '0.2.0-SNAPSHOT');

    expect(manifestOf('workflow-ui').peerDependencies).toEqual({
      svelte: '^5.29.0',
      '@cuioss/ui-base': '0.2.0',
    });
    expect(manifestOf('ui-base').peerDependencies).toEqual({ svelte: '^5.29.0' });
  });

  it('keeps the rest of a manifest as it is', () => {
    const before = manifestOf('workflow-ui');

    stage(directory, '0.0.1');

    expect(manifestOf('workflow-ui')).toEqual({
      ...before,
      peerDependencies: { ...before.peerDependencies, '@cuioss/ui-base': '0.0.1' },
    });
  });

  it('refuses packages that were collected without what they export: nothing was built', () => {
    fs.rmSync(path.join(directory, 'workflow-ui', 'dist'), { recursive: true });

    expect(() => stage(directory, '0.2.0')).toThrow(
      '@cuioss/workflow-ui was collected without what it exports: ./dist/types/viewer/index.d.ts, ./dist/src/viewer/index.js',
    );
  });

  it('refuses a package whose pattern of exports matches no collected file', () => {
    fs.rmSync(path.join(directory, 'workflow-ui', 'dist', 'src', 'contract'), { recursive: true });

    expect(() => stage(directory, '0.2.0')).toThrow(
      '@cuioss/workflow-ui was collected without what it exports: ./dist/src/contract/messages/*.json',
    );
  });

  it('refuses a pattern that only a file of another kind would match', () => {
    fs.rmSync(
      path.join(directory, 'workflow-ui', 'dist', 'src', 'contract', 'messages', 'en.json'),
    );
    fs.writeFileSync(
      path.join(directory, 'workflow-ui', 'dist', 'src', 'contract', 'messages', 'en.txt'),
      '',
    );

    expect(() => stage(directory, '0.2.0')).toThrow(/messages\/\*\.json/);
  });

  it('refuses a directory that holds another package', () => {
    collect('ui-base', { name: 'another', version: '1.0.0' }, []);

    expect(() => stage(directory, '0.2.0')).toThrow(/is the package "another"/);
  });

  it('refuses a directory without the packages', () => {
    fs.rmSync(path.join(directory, 'ui-base'), { recursive: true });

    expect(() => stage(directory, '0.2.0')).toThrow(/ENOENT/);
  });

  it('names the two directories of the artifact', () => {
    expect(Object.keys(PACKAGES)).toEqual(fs.readdirSync(directory).sort());
  });
});

describe('the script', () => {
  it('stages the directory and the version it is called with', () => {
    const out = execFileSync(process.execPath, [SCRIPT, directory, '0.3.0-SNAPSHOT'], {
      encoding: 'utf8',
    });

    expect(out).toBe('packages staged as 0.3.0\n');
    expect(manifestOf('ui-base').version).toBe('0.3.0');
  });

  it('fails without its two arguments', () => {
    expect(() => execFileSync(process.execPath, [SCRIPT, directory], { stdio: 'pipe' })).toThrow(
      /usage: node stage.js/,
    );
  });
});
