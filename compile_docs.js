const fs = require('fs');
const path = require('path');
const { execSync } = require('child_process');

const artifactsDir = path.join('C:', 'Users', 'Eshwar Boini', '.gemini', 'antigravity-ide', 'brain', '88c23ffa-210c-4818-944f-766c2494d3e6');
const outputFileMd = path.join(__dirname, 'BookMyShow_Complete_Guide.md');

const chapters = [
    'chapter_1_overview_architecture.md',
    'chapter_2_database_schema.md',
    'chapter_3_backend_spring_boot.md',
    'chapter_4_workflows.md',
    'chapter_5_apis.md',
    'chapter_6_frontend_react.md',
    'chapter_7_deployment.md',
    'chapter_8_interview_prep.md'
];

let finalMarkdown = '# BookMyShow Clone - Complete Architecture & Interview Guide\n\n';

console.log('Stitching chapters together...');

chapters.forEach(chapter => {
    const filePath = path.join(artifactsDir, chapter);
    if (fs.existsSync(filePath)) {
        console.log(`Adding ${chapter}...`);
        const content = fs.readFileSync(filePath, 'utf-8');
        finalMarkdown += content + '\n\n<div style="page-break-after: always;"></div>\n\n';
    } else {
        console.warn(`Warning: Could not find ${chapter} at ${filePath}`);
    }
});

fs.writeFileSync(outputFileMd, finalMarkdown);
console.log(`Combined Markdown saved to: ${outputFileMd}`);

console.log('Attempting to convert to PDF using md-to-pdf...');
try {
    execSync(`npx md-to-pdf "${outputFileMd}"`, { stdio: 'inherit' });
    console.log('Success! BookMyShow_Complete_Guide.pdf has been generated in this directory.');
} catch (error) {
    console.error('Failed to generate PDF. Make sure you run: npm install -g md-to-pdf');
    console.error('Alternatively, you can open BookMyShow_Complete_Guide.md in VSCode and use a Markdown PDF extension.');
}
