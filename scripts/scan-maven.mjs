import { readFile, writeFile } from 'node:fs/promises';

const [, , report, inventory, ...trees] = process.argv;
if (!report || !inventory || !trees.length) {
    throw new Error('Pass an output path, the packaged JAR listing, and module dependency-tree JSON files.');
}

const coordinates = new Map();
const jarNames = new Set();
function collect(node) {
    const name = node.groupId + ':' + node.artifactId;
    const coordinate = {package: {ecosystem: 'Maven', name}, version: node.version};
    coordinates.set(name + ':' + node.version, coordinate);
    const classifier = node.classifier ? '-' + node.classifier : '';
    jarNames.add(node.artifactId + '-' + node.version + classifier + '.jar');
    for (const child of node.children ?? []) collect(child);
}

for (const filename of trees) {
    const module = JSON.parse(await readFile(filename, 'utf8'));
    for (const dependency of module.children ?? []) collect(dependency);
}

const files = (await readFile(inventory, 'utf8')).split(/\r?\n/);
const libraries = files.filter(line => line.startsWith('BOOT-INF/lib/') && line.endsWith('.jar'))
    .map(line => line.slice('BOOT-INF/lib/'.length));
if (!libraries.length) throw new Error('The archive listing contains no packaged libraries.');
for (const library of libraries) {
    if (jarNames.has(library)) continue;
    const bootTools = /^spring-boot-jarmode-tools-(.+)\.jar$/.exec(library);
    if (!bootTools) throw new Error('Unmapped packaged dependency: ' + library);
    collect({groupId: 'org.springframework.boot', artifactId: 'spring-boot-jarmode-tools', version: bootTools[1]});
}

const queries = [...coordinates.values()];
if (!queries.length) throw new Error('No Maven dependencies found.');
const findings = [];
for (let index = 0; index < queries.length; index += 100) {
    const batch = queries.slice(index, index + 100);
    const response = await fetch('https://api.osv.dev/v1/querybatch', {
        method: 'POST',
        headers: {'Content-Type': 'application/json'},
        body: JSON.stringify({queries: batch}),
        signal: AbortSignal.timeout(60_000)
    });
    if (!response.ok) throw new Error('OSV HTTP ' + response.status);
    const {results} = await response.json();
    if (!Array.isArray(results) || results.length !== batch.length) throw new Error('Incomplete OSV response');
    results.forEach((result, offset) => {
        if (result.vulns?.length) findings.push({coordinate: batch[offset], advisories: result.vulns.map(item => item.id)});
    });
}

await writeFile(report, JSON.stringify({
    source: 'OSV Maven advisories',
    checkedAt: new Date().toISOString(),
    bundledLibraries: libraries,
    packages: queries,
    findings
}, null, 2));
console.log('OSV checked %d versions and flagged %d package versions.', queries.length, findings.length);
for (const finding of findings) {
    console.log('%s:%s %s', finding.coordinate.package.name, finding.coordinate.version, finding.advisories.join(', '));
}
if (findings.length) process.exitCode = 1;
