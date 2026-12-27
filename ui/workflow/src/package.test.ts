// @vitest-environment node
import fs from 'node:fs';
import path from 'node:path';
import { TOKEN_CONTRACT } from '@cuioss/ui-base';
import { describe, expect, it } from 'vitest';
import { literalTexts, styleTargetsLeaving } from './test/boundary.js';
import { LIB, SRC, filesBelow, isTest, nameOf, styleOf, textOf } from './test/sources.js';

/** The directory of the package. */
const PACKAGE = path.resolve(SRC, '..');

/** What a host loads: every file of `src/lib` that is no test. */
const LOADED = filesBelow(LIB).filter((file) => !isTest(file));

/**
 * The words of the hosts, each put together here so that this file does not write one: a word of a
 * dialect has no place in a package that every client uses.
 */
const HOST_WORDS = [
  ['pl', 'an'],
  ['ph', 'ase'],
  ['pro', 'ject'],
  ['docu', 'ment'],
  ['rev', 'iew'],
  ['rel', 'ease'],
].map((parts) => parts.join(''));

/**
 * Where a new word starts inside a name: at a capital after a small letter, at a letter after a
 * digit, and at a sign. A word written with an escape or put together from parts is not found.
 */
const WORD_START =
  /(?<=[a-z0-9])(?=[A-Z])|(?<=[A-Z])(?=[A-Z][a-z])|(?<=\d)(?=[A-Za-z])|[^A-Za-z0-9]+/g;

/**
 * @param text a text or a name
 * @returns the host words that start a word of it
 */
function hostWords(text: string): string[] {
  const words = ` ${text.replaceAll(WORD_START, ' ').toLowerCase()}`;
  return HOST_WORDS.filter((word) => words.includes(` ${word}`));
}

/** A comment of a script, which can stand between the parts of an import. */
const COMMENT = /\/\*[\s\S]*?\*\/|(?<![:'"`\\])\/\/.*$/gm;

/**
 * What a source imports, statically or at run time, and what it exports from elsewhere: every string
 * that follows `from`, `import` or `require`, in any of the three kinds of quotes.
 */
const IMPORTED = /(?:\bfrom|\bimport|\brequire)\s*\(?\s*(['"`])([^'"`\n]+)\1/g;

/**
 * @param code the text of a source
 * @returns the targets of its imports, as written
 */
function targetsIn(code: string): string[] {
  return [...code.replaceAll(COMMENT, '').matchAll(IMPORTED)].map((match) => match[2] ?? '');
}

/**
 * @param file a source
 * @returns the targets of its imports, as written
 */
function importsOf(file: string): string[] {
  return targetsIn(textOf(file));
}

/**
 * @param from the file that imports
 * @param target a relative target, as written
 * @returns the source file the target names: a `.js` target is the `.ts` file beside it
 */
function sourceOf(from: string, target: string): string {
  const file = path.resolve(path.dirname(from), target);
  const typed = file.replace(/\.js$/, '.ts');
  return isFile(typed) ? typed : file;
}

/**
 * @param file a path
 * @returns whether a file is there: a directory is none, so a target that names one is not followed
 *   and is reported
 */
function isFile(file: string): boolean {
  return fs.statSync(file, { throwIfNoEntry: false })?.isFile() ?? false;
}

/**
 * @param entry a source
 * @returns every source it loads, itself included, and every package it names
 */
function loadedBy(entry: string): { files: string[]; packages: string[] } {
  const files = new Set<string>();
  const packages = new Set<string>();
  const open = [entry];
  for (let file = open.pop(); file !== undefined; file = open.pop()) {
    if (files.has(file)) {
      continue;
    }
    files.add(file);
    if (!/\.(?:ts|js|svelte)$/.test(file)) {
      continue;
    }
    for (const target of importsOf(file)) {
      if (target.startsWith('.')) {
        open.push(sourceOf(file, target));
      } else {
        packages.add(target);
      }
    }
  }
  return { files: [...files], packages: [...packages].sort() };
}

describe('the words of the package', () => {
  it('are no words of a host: none stands in a source a host loads, nor in its name', () => {
    const naming = [...LOADED, path.join(PACKAGE, 'package.json')].flatMap((file) =>
      [...hostWords(nameOf(file)), ...hostWords(textOf(file))].map(
        (word) => `${nameOf(file)}: ${word}`,
      ),
    );

    expect(LOADED.length).toBeGreaterThan(30);
    expect(naming).toEqual([]);
  });

  it.each([
    ['a word of its own', `the ${HOST_WORDS[0]} of the week`, [HOST_WORDS[0]]],
    ['a word in capitals', HOST_WORDS[1]?.toUpperCase(), [HOST_WORDS[1]]],
    ['its plural', `${HOST_WORDS[2]}s`, [HOST_WORDS[2]]],
    ['a word inside a name', `current${HOST_WORDS[3]?.replace('d', 'D')}Id`, [HOST_WORDS[3]]],
    ['a word after a digit', `step2${HOST_WORDS[0]}`, [HOST_WORDS[0]]],
    ['a word in a constant', `MAX_${HOST_WORDS[4]?.toUpperCase()}_COUNT`, [HOST_WORDS[4]]],
    ['a word in an id of a dialect', `${HOST_WORDS[3]}.${HOST_WORDS[4]}`, HOST_WORDS.slice(3, 5)],
    ['a word in a key', `workflow.${HOST_WORDS[5]}.label`, [HOST_WORDS[5]]],
    ['a word that starts a longer one', `${HOST_WORDS[5]}d`, [HOST_WORDS[5]]],
  ])('finds %s', (_, text, found) => {
    expect(hostWords(text ?? '')).toEqual(found);
  });

  it.each([
    ['a word that only holds one', `ex${HOST_WORDS[0]}ation`],
    ['a word that ends in one', `p${HOST_WORDS[4]}`],
    ['the words of the package itself', 'the unit, its states, its routes and its findings'],
  ])('accepts %s', (_, text) => {
    expect(hostWords(text ?? '')).toEqual([]);
  });
});

describe('what loading the viewer loads', () => {
  const loaded = loadedBy(path.join(LIB, 'viewer', 'index.ts'));

  it('is the viewer and the contract, and nothing of the editor', () => {
    const elsewhere = loaded.files
      .map(nameOf)
      .filter((name) => !/^lib\/(?:viewer|contract)\//.test(name));

    expect(loaded.files.length).toBeGreaterThan(12);
    expect(loaded.files.map(nameOf)).toContain('lib/viewer/UnitFlow.svelte');
    expect(loaded.files.map(nameOf)).toContain('lib/contract/messages/en.json');
    expect(elsewhere).toEqual([]);
    expect(loaded.files.filter((file) => !isFile(file)).map(nameOf)).toEqual([]);
  });

  it('names no package but the base and Svelte', () => {
    expect(loaded.packages).toEqual(['@cuioss/ui-base', 'svelte', 'svelte/reactivity']);
  });

  it('is the one entry of the package that a host loads components from', () => {
    const manifest = JSON.parse(textOf(path.join(PACKAGE, 'package.json'))) as {
      exports: Record<string, unknown>;
    };

    expect(manifest.exports['./viewer']).toEqual({
      types: './dist/types/viewer/index.d.ts',
      svelte: './dist/src/viewer/index.js',
    });
    expect(Object.keys(manifest.exports).filter((key) => /edit/.test(key))).toEqual([]);
  });

  it.each([
    ['a static import', "import { a } from '../editor/a.js';", '../editor/a.js'],
    ['an import for its effect', "import '../editor/a.js';", '../editor/a.js'],
    ['a re-export', "export * from '../editor/index.js';", '../editor/index.js'],
    ['a named re-export', "export { a } from '../editor/a.js';", '../editor/a.js'],
    ['an import at run time', "const a = () => import('../editor/a.js');", '../editor/a.js'],
    ['a type import', "import type { A } from '../editor/a.js';", '../editor/a.js'],
    ['an import without a blank', "import{a}from'../editor/a.js';", '../editor/a.js'],
    [
      'an import with a comment',
      "import { a /* it's */ } from '../editor/a.js';",
      '../editor/a.js',
    ],
    [
      'an import under a quoted name',
      "import { 'a-b' as c } from '../editor/a.js';",
      '../editor/a.js',
    ],
    [
      'an import over several lines',
      "import {\n  a,\n  b,\n} from '../editor/a.js';",
      '../editor/a.js',
    ],
    ['a template as the target', 'const a = () => import(`../editor/a.js`);', '../editor/a.js'],
    [
      'a comment before the target',
      "const a = () => import(/* x */ '../editor/a.js');",
      '../editor/a.js',
    ],
    ['an import by require', "import a = require('../editor/a.js');", '../editor/a.js'],
    ['an import of a style', "@import '../editor/a.css';", '../editor/a.css'],
  ])('follows %s', (_, code, target) => {
    expect(targetsIn(code)).toEqual([target]);
  });
});

describe('the files of the package', () => {
  it('are of the kinds the checks read: no other kind of source can carry an import past them', () => {
    const kinds = new Set(filesBelow(LIB).map((file) => path.extname(file)));

    expect([...kinds].sort()).toEqual(['.json', '.svelte', '.svg', '.ts']);
  });

  it('follow a directory that a target names to no file', () => {
    expect(isFile(LIB)).toBe(false);
    expect(isFile(path.join(LIB, 'viewer', 'index.ts'))).toBe(true);
    expect(isFile(path.join(LIB, 'viewer', 'none.ts'))).toBe(false);
  });
});

describe('the style of a component', () => {
  it('is its style block, not one a comment or a script writes out before it', () => {
    const component =
      "<script>const a = '<style>p{}</style>';</script><!-- <style></style> --><p></p><style>p { color: var(--host-only); }</style>";

    expect(styleOf(component)).toBe('p { color: var(--host-only); }');
    expect(styleOf('<p></p>')).toBe('');
  });

  it('is read in the order of the source: a script that writes the start of a comment hides nothing', () => {
    const component =
      "<script>const marker = '<!--';</script><p></p><style>p { color: var(--host-only); }</style><!-- the end -->";

    expect(styleOf(component)).toBe('p { color: var(--host-only); }');
    expect(styleOf('<!-- <script> --><style>a{}</style><!-- </script> -->')).toBe('a{}');
  });
});

describe('the look of the package', () => {
  const styled = LOADED.filter((file) => /\.(?:css|svelte)$/.test(file));

  it('comes from the tokens of the base alone: a style reads no other custom property', () => {
    const foreign = styled.flatMap((file) => {
      const text = textOf(file);
      // A property a component sets itself, on its own element, is its own.
      const own = new Set([...text.matchAll(/\bstyle:(--[\w-]+)/g)].map((match) => match[1]));
      return [...styleOf(text).matchAll(/var\(\s*(--[\w-]+)/g)]
        .map((match) => match[1] as string)
        .filter((name) => !own.has(name) && !(TOKEN_CONTRACT as readonly string[]).includes(name))
        .map((name) => `${nameOf(file)}: ${name}`);
    });

    expect(styled.length).toBeGreaterThanOrEqual(5);
    expect(foreign).toEqual([]);
  });

  it('imports no style: a style of a component stands in the component', () => {
    const importing = styled
      .filter((file) =>
        /@import\b/i.test(file.endsWith('.svelte') ? styleOf(textOf(file)) : textOf(file)),
      )
      .map(nameOf);

    expect(importing).toEqual([]);
    expect(/@import\b/i.test('@IMPORT url(../editor/a.css);')).toBe(true);
  });

  it('loads nothing from outside in a style: no import and no address leaves the package', () => {
    const leaving = styled.flatMap((file) => {
      const text = textOf(file);
      const css = file.endsWith('.svelte') ? styleOf(text) : text;
      return styleTargetsLeaving(css, file, PACKAGE).map((target) => `${nameOf(file)}: ${target}`);
    });

    expect(leaving).toEqual([]);
  });
});

describe('the texts of the package', () => {
  it('are no part of a component a host loads: what a person reads is a prop or a key', () => {
    const components = LOADED.filter((file) => file.endsWith('.svelte'));
    const literals = components.flatMap((file) =>
      literalTexts(textOf(file)).map((text) => `${nameOf(file)}: ${text}`),
    );

    expect(components.length).toBeGreaterThan(0);
    expect(literals).toEqual([]);
  });

  it('finds a word a component writes out', () => {
    expect(literalTexts('<p>{count} findings</p>')).toEqual(['findings']);
    expect(literalTexts('<button aria-label="Open">{label}</button>')).toEqual(['Open']);
    expect(literalTexts("<button aria-label='Open'>{label}</button>")).toEqual(['Open']);
    expect(literalTexts('<button aria-label=Open>{label}</button>')).toEqual(['Open']);
    expect(literalTexts("<button aria-label='Open {label}'>{label}</button>")).toEqual(['Open']);
    expect(literalTexts("<button aria-label='{label}'>{label}</button>")).toEqual([]);
    expect(literalTexts('<button aria-label="{label}">{label}</button>')).toEqual([]);
    expect(literalTexts('<button aria-label="{name({ value: count })}">{label}</button>')).toEqual(
      [],
    );
    expect(literalTexts("<p>{text('workflow.flow.here')} → {target}</p>")).toEqual([]);
  });
});

describe('what the Maven module collects of a package', () => {
  const pom = textOf(path.resolve(PACKAGE, '..', 'pom.xml'));

  it.each([
    ['base', 'ui-base'],
    ['workflow', 'workflow-ui'],
  ])('leaves out what the files list of %s leaves out', (directory, name) => {
    const manifest = JSON.parse(textOf(path.resolve(PACKAGE, '..', directory, 'package.json'))) as {
      files: string[];
    };
    const resource =
      [...pom.matchAll(/<resource>([\s\S]*?)<\/resource>/g)]
        .map((match) => match[1] ?? '')
        .find(
          (each) =>
            each.includes(`<directory>${directory}</directory>`) &&
            each.includes(`<targetPath>${name}</targetPath>`),
        ) ?? '';
    const kept = [...resource.matchAll(/<include>([^<]+)<\/include>/g)].map((m) => m[1]);
    const left = [...resource.matchAll(/<exclude>([^<]+)<\/exclude>/g)].map((m) => m[1]);

    expect(kept).toEqual([
      'package.json',
      ...manifest.files.filter((entry) => !entry.startsWith('!')).map((entry) => `${entry}/**`),
    ]);
    expect(left.map((entry) => entry?.replace(/\/\*\*$/, ''))).toEqual(
      manifest.files.filter((entry) => entry.startsWith('!')).map((entry) => entry.slice(1)),
    );
  });
});
