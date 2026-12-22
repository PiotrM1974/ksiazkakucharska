const fs = require('fs');
const crypto = require('crypto');
const path = require('path');
const manifest = JSON.parse(fs.readFileSync(path.join(__dirname, 'step-photo-assignments.json'), 'utf8'));
const unique = new Map();
for (const asset of manifest) if (!unique.has(asset.path)) unique.set(asset.path, asset);
let source = 0, android = 0, web = 0;
const problems = [];
for (const [mediaPath, asset] of unique) {
  const filename = path.basename(mediaPath);
  const paths = [
    ['source', path.join(__dirname, mediaPath.replace(/^media[\\/]/, ''))],
    ['android', path.join(__dirname, '..', '..', 'app', 'src', 'main', 'assets', 'steps', filename)],
    ['web', path.join(__dirname, '..', '..', 'web-preview', 'assets', 'steps', filename)]
  ];
  const hashes = [];
  for (const [kind, file] of paths) {
    try {
      const hash = crypto.createHash('sha256').update(fs.readFileSync(file)).digest('hex').toUpperCase();
      hashes.push(hash);
      if (kind === 'source') source++;
      if (kind === 'android') android++;
      if (kind === 'web') web++;
      if (kind === 'source' && asset.sha256 && hash !== asset.sha256.toUpperCase()) problems.push({asset: asset.assetId, kind, issue: 'manifest SHA mismatch'});
    } catch (error) { problems.push({asset: asset.assetId, kind, issue: error.code || error.message}); }
  }
  if (hashes.length === 3 && hashes.some(hash => hash !== hashes[0])) problems.push({asset: asset.assetId, issue: 'copy SHA mismatch'});
}
const queue = JSON.parse(fs.readFileSync(path.join(__dirname, 'visual-review-queue.json'), 'utf8'));
const queueCounts = queue.steps.reduce((counts, step) => (counts[step.status] = (counts[step.status] || 0) + 1, counts), {});
console.log(JSON.stringify({assets: manifest.length, assignments: manifest.reduce((n, asset) => n + asset.assignments.length, 0), uniquePaths: unique.size, source, android, web, checked: source + android + web, problems, queue: queueCounts}, null, 2));
if (problems.length) process.exitCode = 1;
