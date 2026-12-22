const fs=require('fs');const m=JSON.parse(fs.readFileSync('catalog-staging/media/step-photo-assignments.json','utf8')),q=JSON.parse(fs.readFileSync('catalog-staging/media/visual-review-queue.json','utf8'));const base=x=>`${x.recipeId}|${x.deviceKind}|${x.stepIndex}`;const qExact=new Map(q.steps.map(s=>[s.key,s])),qBase=new Map();for(const s of q.steps){const k=base(s);if(!qBase.has(k))qBase.set(k,[]);qBase.get(k).push(s)}let absent=0,noStep=0,ambiguous=0,extra=0;const ex=[];const assignmentStep=x=>x.variantId?`${base(x)}|${x.variantId}`:base(x);const getStep=x=>x.variantId?qExact.get(assignmentStep(x)):(qExact.get(base(x))||((qBase.get(base(x))||[]).length===1?qBase.get(base(x))[0]:null));for(const a of m)for(const x of a.assignments){const s=getStep(x);if(!s){const rows=qBase.get(base(x))||[];if(rows.length>1)ambiguous++;else noStep++;if(ex.length<30)ex.push({type:rows.length>1?'ambiguous-or-variant-mismatch':'no-step',key:assignmentStep(x),asset:a.assetId})}else if(!s.gallery.some(g=>g.assetId===a.assetId)){absent++;if(ex.length<30)ex.push({type:'not-in-gallery',key:s.key,asset:a.assetId,gallery:s.gallery.map(g=>g.assetId)})}}
const am=new Map();for(const a of m)for(const x of a.assignments){const k=assignmentStep(x);if(!am.has(k))am.set(k,new Set());am.get(k).add(a.assetId)}for(const s of q.steps)for(const g of s.gallery)if(!am.get(s.key)?.has(g.assetId))extra++;
console.log(JSON.stringify({manifestAssignments:m.reduce((n,a)=>n+a.assignments.length,0),queueGalleryReferences:q.steps.reduce((n,s)=>n+s.gallery.length,0),manifestAssignmentMissingFromQueue:absent,staleOrNoStep:noStep,ambiguousVariantAssignments:ambiguous,queueGalleryMissingFromManifest:extra,examples:ex},null,2));

// Coverage alone cannot detect swapped frames or a review attached to stale content.
const crypto = require('node:crypto');
const assets = new Map(m.map(asset => [asset.assetId, asset]));
const problems = [];
const counts = {};
if (assets.size !== m.length) problems.push('duplicate assetId');
if (qExact.size !== q.steps.length) problems.push('duplicate step key');
for (const asset of m) {
  const keys = asset.assignments.map(assignmentStep);
  if (!keys.length || new Set(keys).size !== keys.length) problems.push(asset.assetId);
}
for (const {key, text, gallery, fingerprint, status} of q.steps) {
  counts[status] = (counts[status] ?? 0) + 1;
  const actual = crypto.createHash('sha256').update(JSON.stringify({text, gallery})).digest('hex');
  if (actual !== fingerprint) problems.push([key, 'stale fingerprint']);
  if (!gallery.length || new Set(gallery.map(frame => frame.path)).size !== gallery.length) {
    problems.push([key, 'empty gallery or repeated file']);
  }
  for (const frame of gallery) {
    const asset = assets.get(frame.assetId);
    if (!asset || asset.path !== frame.path || asset.sha256?.toLowerCase() !== frame.sha256?.toLowerCase()) {
      problems.push([key, frame.assetId, 'file or digest mismatch']);
    }
  }
}
for (const status of new Set([...Object.keys(counts), ...Object.keys(q.counts)])) {
  if ((counts[status] ?? 0) !== (q.counts[status] ?? 0)) problems.push([status, 'wrong count']);
}
console.log({counts, problems: problems.length, examples: problems.slice(0, 10)});
if (absent || noStep || ambiguous || extra || problems.length) process.exitCode = 1;
