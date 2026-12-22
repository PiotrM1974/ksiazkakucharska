const fs = require('node:fs');
const path = require('node:path');
const { steps } = require('./visual-review-queue.json');
const android = require('../../app/src/main/assets/step-photo-assignments.json');
const script = fs.readFileSync(path.resolve(__dirname, '../../web-preview/data/step-photo-assignments.js'), 'utf8');
const web = JSON.parse(script.trim().replace(/^window\.STEP_PHOTO_ASSIGNMENTS=/, '').replace(/;$/, ''));

for (const [platform, rows] of Object.entries({android, web})) {
  const galleries = new Map();
  for (const row of rows) {
    const key = [row.recipeId, row.deviceKind, row.stepIndex, row.variantId ?? ''].join('|');
    if (!galleries.has(key)) galleries.set(key, []);
    galleries.get(key).push(row.path);
  }
  const mismatches = [];
  for (const step of steps) {
    const shared = [step.recipeId, step.deviceKind, step.stepIndex, ''].join('|');
    const variant = step.key.split('|')[3];
    const actual = [...(galleries.get(shared) ?? []), ...(variant ? galleries.get(shared + variant) ?? [] : [])];
    const expected = step.gallery.map(frame => 'steps/' + path.basename(frame.path));
    if (JSON.stringify(actual) !== JSON.stringify(expected)) mismatches.push(step.key);
  }
  console.log({platform, checked: steps.length, mismatches});
  if (mismatches.length) process.exitCode = 1;
}
