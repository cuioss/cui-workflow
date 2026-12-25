const NO_STYLE = /(?:^|\s)none(?:\s|$)/i;
const ZERO_WIDTH = /(?:^|\s)[.0]+[a-z]*(?:\s|$)/i;

/**
 * A style takes its look from tokens, so no literal colour stands in one. An exception is a
 * disable that names its rule and says why; one that does not, or that nothing needs, is itself a finding.
 */
export default {
  reportDescriptionlessDisables: true,
  reportNeedlessDisables: true,
  reportUnscopedDisables: true,
  overrides: [
    {
      files: ['**/*.svelte'],
      customSyntax: 'postcss-html',
    },
    {
      // A token file is where a host writes its colours. The copies of the hosts' files are test data.
      files: ['src/test/tokens/*.css'],
      rules: {
        'color-no-hex': null,
        'color-named': null,
        'function-disallowed-list': null,
      },
    },
  ],
  rules: {
    'block-no-empty': true,
    'no-duplicate-selectors': true,
    'color-no-hex': true,
    'color-named': 'never',
    'function-disallowed-list': [/^(?:rgba?|hsla?|hwb|lab|lch|oklab|oklch|color)$/i],
    'declaration-property-value-disallowed-list': {
      // The focus ring is never switched off, neither by its style nor by a width of zero.
      outline: [NO_STYLE, ZERO_WIDTH],
      'outline-style': [NO_STYLE],
      'outline-width': [ZERO_WIDTH],
    },
  },
};
