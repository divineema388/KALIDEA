import express from 'express';
import fs from 'fs';
import path from 'path';
import JSZip from 'jszip';
import { createServer as createViteServer } from 'vite';

const app = express();
const PORT = 3000;
const ROOT_DIR = process.cwd();
const ANDROID_DIR = path.join(ROOT_DIR, 'android-project');
const WORKFLOWS_DIR = path.join(ROOT_DIR, '.github');

interface FileEntry {
  path: string;
  name: string;
  size: number;
  category: string;
}

function walkDir(baseDir: string, currentDir: string, prefix: string, results: FileEntry[]) {
  if (!fs.existsSync(currentDir)) return;
  const entries = fs.readdirSync(currentDir, { withFileTypes: true });
  for (const entry of entries) {
    const fullPath = path.join(currentDir, entry.name);
    const relPath = prefix ? `${prefix}/${entry.name}` : entry.name;
    if (entry.isDirectory()) {
      walkDir(baseDir, fullPath, relPath, results);
    } else {
      const stat = fs.statSync(fullPath);
      let category = 'Config';
      if (relPath.endsWith('.java')) category = 'Java';
      else if (relPath.endsWith('.xml')) category = 'XML';
      else if (relPath.endsWith('.gradle') || relPath.endsWith('.properties') || relPath.endsWith('gradlew')) category = 'Gradle';
      else if (relPath.endsWith('.yml')) category = 'Workflow';
      results.push({ path: relPath, name: entry.name, size: stat.size, category });
    }
  }
}

function resolveSafeFile(relPath: string): string | null {
  if (!relPath || relPath.includes('..')) return null;
  if (relPath.startsWith('.github/')) {
    const candidate = path.resolve(ROOT_DIR, relPath);
    if (candidate.startsWith(WORKFLOWS_DIR) && fs.existsSync(candidate)) return candidate;
    return null;
  }
  const candidate = path.resolve(ANDROID_DIR, relPath);
  if (candidate.startsWith(ANDROID_DIR) && fs.existsSync(candidate)) return candidate;
  return null;
}

app.get('/api/project-tree', (_req, res) => {
  const files: FileEntry[] = [];
  walkDir(ANDROID_DIR, ANDROID_DIR, '', files);
  walkDir(ROOT_DIR, WORKFLOWS_DIR, '.github', files);
  files.sort((a, b) => a.path.localeCompare(b.path));
  res.json({ files });
});

app.get('/api/project-file', (req, res) => {
  const relPath = String(req.query.path || '');
  const resolved = resolveSafeFile(relPath);
  if (!resolved) {
    res.status(404).json({ error: 'File not found' });
    return;
  }
  const content = fs.readFileSync(resolved, 'utf8');
  res.json({ path: relPath, content });
});

app.get('/api/download-zip', async (_req, res) => {
  try {
    const zip = new JSZip();
    const files: FileEntry[] = [];
    walkDir(ANDROID_DIR, ANDROID_DIR, '', files);
    walkDir(ROOT_DIR, WORKFLOWS_DIR, '.github', files);

    for (const file of files) {
      const resolved = resolveSafeFile(file.path);
      if (resolved) {
        const content = fs.readFileSync(resolved);
        zip.file(file.path, content);
      }
    }

    const buffer = await zip.generateAsync({ type: 'nodebuffer', compression: 'DEFLATE' });
    res.setHeader('Content-Type', 'application/zip');
    res.setHeader('Content-Disposition', 'attachment; filename="DEA-Labs-LAN-Chat-Android.zip"');
    res.send(buffer);
  } catch (err) {
    res.status(500).json({ error: 'Failed to generate ZIP archive' });
  }
});

async function startServer() {
  if (process.env.NODE_ENV === 'production') {
    app.use(express.static(path.join(ROOT_DIR, 'dist')));
    app.get('*', (_req, res) => {
      res.sendFile(path.join(ROOT_DIR, 'dist', 'index.html'));
    });
  } else {
    const vite = await createViteServer({
      server: { middlewareMode: true },
      appType: 'spa',
    });
    app.use(vite.middlewares);
  }

  app.listen(PORT, '0.0.0.0', () => {
    console.log(`DEA Labs LAN Chat server running on http://0.0.0.0:${PORT}`);
  });
}

startServer();
