import fs from 'node:fs';

const csvPath = process.argv[2] || 'shopping-list.csv';
if (!fs.existsSync(csvPath)) {
  console.error(`ERROR: ${csvPath} not found.`);
  process.exit(1);
}

const raw = fs.readFileSync(csvPath, 'utf8').replace(/^\uFEFF/, '');
const lines = raw.split(/\r?\n/).map((line) => line.trim()).filter(Boolean);

if (lines.length < 2) {
  console.error(`ERROR: ${csvPath} must contain a header row and at least one product row.`);
  process.exit(1);
}

const header = lines[0].split(',').map((col) => col.trim().toLowerCase());
if (header.length < 3 || header.length > 4 || header.slice(0, 3).join(',') !== 'product,quantity,mode' || (header[3] && header[3] !== 'brand')) {
  console.error(`ERROR: Invalid CSV header '${lines[0]}'. Expected: product,quantity,mode,brand`);
  process.exit(1);
}

const allowedModes = new Set(['PREMIUM', 'BUDGET', 'BRAND', 'BALANCED']);
for (let i = 1; i < lines.length; i++) {
  const cols = lines[i].split(',');
  if (cols.length < 3 || cols.length > 4) {
    console.error(`ERROR line ${i + 1}: Invalid column count in '${lines[i]}'.`);
    process.exit(1);
  }
  const product = cols[0].trim();
  const qty = cols[1].trim();
  const mode = cols[2].trim().toUpperCase();
  const brand = (cols[3] || '').trim();

  if (!product) {
    console.error(`ERROR line ${i + 1}: Empty product name.`);
    process.exit(1);
  }
  if (!/^[1-9]\d*$/.test(qty)) {
    console.error(`ERROR line ${i + 1}: Invalid quantity '${qty}' for '${product}'.`);
    process.exit(1);
  }
  if (!allowedModes.has(mode)) {
    console.error(`ERROR line ${i + 1}: Invalid shopping mode '${mode}' for '${product}'.`);
    process.exit(1);
  }
  if (mode === 'BRAND' && !brand) {
    console.error(`ERROR line ${i + 1}: Preferred brand is required for BRAND mode on '${product}'.`);
    process.exit(1);
  }

  console.log(`Validated row ${i}: ${product} | qty=${qty} | mode=${mode}${brand ? ` | brand=${brand}` : ''}`);
}

console.log(`CSV input validation PASSED (${lines.length - 1} items).`);
