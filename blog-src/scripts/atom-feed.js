/* 生成站点 Atom Feed，无需外部插件 */
const urlFor = hexo.extend.helper.get('url_for').bind(hexo);

function escapeXml(value) {
  return String(value == null ? '' : value)
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;')
    .replace(/'/g, '&apos;');
}

function stripHtml(value) {
  return String(value == null ? '' : value)
    .replace(/<[^>]*>/g, '')
    .replace(/\s+/g, ' ')
    .trim();
}

hexo.extend.generator.register('atom-feed', function (locals) {
  const config = hexo.config;
  const siteUrl = String(config.url || '').replace(/\/$/, '');
  const posts = locals.posts.sort('-date').limit(20);
  const feedUpdated = posts.length ? posts.first().date : new Date();

  const entries = posts.map(function (post) {
    const link = siteUrl + urlFor(post.path);
    const summary = escapeXml(stripHtml(post.excerpt || post.content || '').slice(0, 200));
    return [
      '  <entry>',
      '    <title>' + escapeXml(post.title) + '</title>',
      '    <id>' + escapeXml(link) + '</id>',
      '    <link href="' + escapeXml(link) + '" />',
      '    <published>' + post.date.toISOString() + '</published>',
      '    <updated>' + (post.updated || post.date).toISOString() + '</updated>',
      '    <summary type="text">' + summary + '</summary>',
      '  </entry>'
    ].join('\n');
  }).join('\n');

  const xml = [
    '<?xml version="1.0" encoding="UTF-8"?>',
    '<feed xmlns="http://www.w3.org/2005/Atom">',
    '  <title>' + escapeXml(config.title) + '</title>',
    '  <subtitle>' + escapeXml(config.subtitle) + '</subtitle>',
    '  <link href="' + escapeXml(siteUrl + urlFor('/atom.xml')) + '" rel="self" />',
    '  <link href="' + escapeXml(siteUrl + urlFor('/')) + '" />',
    '  <id>' + escapeXml(siteUrl + urlFor('/')) + '</id>',
    '  <updated>' + feedUpdated.toISOString() + '</updated>',
    '  <author><name>' + escapeXml(config.author) + '</name></author>',
    entries,
    '</feed>'
  ].join('\n');

  return { path: 'atom.xml', data: xml };
});
