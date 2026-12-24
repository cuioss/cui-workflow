/**
 * A style takes its look from tokens, so no literal colour stands in one. An exception a disable
 * that names its rule and says why; one that does not, or that nothing needs, is itself a finding.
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
  ],
  rules: {
    'block-no-empty': true,
    'no-duplicate-selectors': true,
    'color-no-hex': true,
    'color-named': 'never',
    'function-disallowed-list': [
      'rgb',
      'rgba',
      'hsl',
      'hsla',
      'hwb',
      'lab',
      'lch',
      'oklab',
      'oklch',
      'color',
    ],
    'declaration-property-value-disallowed-list': {
      // The focus ring is never switched off.
      outline: ['none', '0'],
      'outline-style': ['none'],
    },
  },
};
