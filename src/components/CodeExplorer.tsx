import { useCallback, useEffect, useMemo, useState } from 'react';
import { Check, Copy, Download, FileCode2, FolderTree, RefreshCw, Search } from 'lucide-react';

interface ProjectFile {
  path: string;
  name: string;
  size: number;
  category: string;
}

async function fetchJsonWithRetry<T>(url: string, signal: AbortSignal, retries = 2): Promise<T> {
  let lastError: unknown;
  for (let attempt = 0; attempt <= retries; attempt++) {
    try {
      const response = await fetch(url, { signal });
      if (!response.ok) {
        throw new Error(`Request failed (${response.status})`);
      }
      return (await response.json()) as T;
    } catch (err) {
      if (signal.aborted) throw err;
      lastError = err;
      if (attempt < retries) {
        await new Promise((resolve) => setTimeout(resolve, 450 * (attempt + 1)));
      }
    }
  }
  throw lastError;
}

export function CodeExplorer() {
  const [files, setFiles] = useState<ProjectFile[]>([]);
  const [selectedPath, setSelectedPath] = useState<string>('');
  const [fileContent, setFileContent] = useState<string>('');
  const [loadingTree, setLoadingTree] = useState(true);
  const [loadingFile, setLoadingFile] = useState(false);
  const [treeError, setTreeError] = useState<string | null>(null);
  const [fileError, setFileError] = useState<string | null>(null);
  const [searchQuery, setSearchQuery] = useState('');
  const [categoryFilter, setCategoryFilter] = useState<string>('All');
  const [copied, setCopied] = useState(false);
  const [reloadNonce, setReloadNonce] = useState(0);

  const loadTree = useCallback((signal: AbortSignal) => {
    setLoadingTree(true);
    setTreeError(null);
    fetchJsonWithRetry<{ files?: ProjectFile[] }>('/api/project-tree', signal)
      .then((data) => {
        const list = data.files || [];
        setFiles(list);
        const defaultFile =
          list.find((f) => f.path.endsWith('ChatServer.java')) ||
          list.find((f) => f.path.endsWith('.java')) ||
          list[0];
        if (defaultFile) {
          setSelectedPath((prev) => prev || defaultFile.path);
        }
      })
      .catch((err) => {
        if (!signal.aborted) {
          setTreeError(err instanceof Error ? err.message : 'Unable to load project files');
        }
      })
      .finally(() => {
        if (!signal.aborted) setLoadingTree(false);
      });
  }, []);

  useEffect(() => {
    const controller = new AbortController();
    loadTree(controller.signal);
    return () => controller.abort();
  }, [loadTree, reloadNonce]);

  useEffect(() => {
    if (!selectedPath) return;
    const controller = new AbortController();
    setLoadingFile(true);
    setFileError(null);
    fetchJsonWithRetry<{ content?: string }>(
      `/api/project-file?path=${encodeURIComponent(selectedPath)}`,
      controller.signal
    )
      .then((data) => {
        setFileContent(data.content || '');
      })
      .catch((err) => {
        if (!controller.signal.aborted) {
          setFileError(err instanceof Error ? err.message : 'Unable to load source file');
        }
      })
      .finally(() => {
        if (!controller.signal.aborted) setLoadingFile(false);
      });

    return () => controller.abort();
  }, [selectedPath, reloadNonce]);

  const categories = ['All', 'Java', 'XML', 'Gradle', 'Workflow'];

  const filteredFiles = useMemo(() => {
    return files.filter((f) => {
      const matchCat = categoryFilter === 'All' || f.category === categoryFilter;
      const matchSearch =
        !searchQuery.trim() ||
        f.path.toLowerCase().includes(searchQuery.trim().toLowerCase());
      return matchCat && matchSearch;
    });
  }, [files, categoryFilter, searchQuery]);

  const handleCopy = async () => {
    if (!fileContent) return;
    try {
      await navigator.clipboard.writeText(fileContent);
      setCopied(true);
      setTimeout(() => setCopied(false), 1600);
    } catch {
      // Clipboard API unavailable in restricted contexts
    }
  };

  const lines = fileContent.split('\n');

  return (
    <div className="mx-auto max-w-[1400px] px-6 py-8">
      <div className="mb-6 flex flex-wrap items-center justify-between gap-4 border-b border-stone-200 pb-5 dark:border-slate-800">
        <div>
          <h1 className="text-2xl font-bold tracking-tight text-stone-900 dark:text-slate-100">
            Android Studio Source Explorer
          </h1>
          <p className="mt-1 text-sm text-stone-500 dark:text-slate-400">
            <span>com.dealabs.landchat</span>
            <span className="mx-2" aria-hidden="true">·</span>
            <span className="tabular-nums">{files.length} source files</span>
            <span className="mx-2" aria-hidden="true">·</span>
            <span>Java 17, XML Layouts, Room DB &amp; Gradle</span>
          </p>
        </div>

        <a
          href="/api/download-zip"
          download="DEA-Labs-LAN-Chat-Android.zip"
          className="inline-flex items-center gap-2 rounded-lg bg-[#128C7E] px-4 py-2.5 text-sm font-semibold text-white transition-colors hover:bg-[#075E54] whitespace-nowrap shrink-0"
        >
          <Download className="h-4 w-4" />
          Download Android Project (.zip)
        </a>
      </div>

      <div className="grid grid-cols-1 gap-6 lg:grid-cols-12">
        {/* File Tree Sidebar */}
        <aside className="rounded-xl border border-stone-200 bg-white dark:border-slate-800 dark:bg-slate-900 lg:col-span-4">
          <div className="border-b border-stone-200 p-3 dark:border-slate-800">
            <div className="relative">
              <Search className="pointer-events-none absolute left-3 top-2.5 h-4 w-4 text-stone-400" />
              <input
                type="text"
                value={searchQuery}
                onChange={(e) => setSearchQuery(e.target.value)}
                placeholder="Filter Java, XML, Gradle files..."
                className="w-full rounded-lg border border-stone-200 bg-stone-50 py-2 pl-9 pr-3 text-sm text-stone-900 focus:border-[#128C7E] focus:outline-none dark:border-slate-700 dark:bg-slate-800 dark:text-slate-100"
              />
            </div>

            <div className="mt-2.5 flex flex-wrap gap-1 rounded-lg bg-stone-100 p-1 dark:bg-slate-800">
              {categories.map((cat) => (
                <button
                  key={cat}
                  onClick={() => setCategoryFilter(cat)}
                  className={`rounded-md px-2.5 py-1 text-xs font-medium transition-colors whitespace-nowrap shrink-0 ${
                    categoryFilter === cat
                      ? 'bg-white text-stone-900 shadow-sm dark:bg-slate-700 dark:text-white'
                      : 'text-stone-600 hover:text-stone-900 dark:text-slate-400 dark:hover:text-white'
                  }`}
                >
                  {cat}
                </button>
              ))}
            </div>
          </div>

          <div className="max-h-[640px] overflow-y-auto divide-y divide-stone-100 dark:divide-slate-800/80">
            {loadingTree ? (
              <div className="p-6 text-sm text-stone-500">Loading project tree...</div>
            ) : treeError ? (
              <div className="p-6 text-sm text-stone-600 dark:text-slate-300">
                <p>Could not load file tree ({treeError}).</p>
                <button
                  onClick={() => setReloadNonce((n) => n + 1)}
                  className="mt-3 inline-flex items-center gap-1.5 rounded-lg bg-[#128C7E] px-3 py-1.5 text-xs font-semibold text-white"
                >
                  <RefreshCw className="h-3.5 w-3.5" />
                  Retry
                </button>
              </div>
            ) : filteredFiles.length === 0 ? (
              <div className="p-6 text-sm text-stone-500">No files match your filter.</div>
            ) : (
              filteredFiles.map((file) => {
                const active = file.path === selectedPath;
                const shortDir = file.path
                  .replace('app/src/main/java/com/dealabs/landchat/', 'java/.../')
                  .replace('app/src/main/res/', 'res/');
                return (
                  <button
                    key={file.path}
                    onClick={() => setSelectedPath(file.path)}
                    className={`flex w-full items-center justify-between px-3.5 py-2.5 text-left transition-colors ${
                      active
                        ? 'bg-emerald-50 text-[#075E54] dark:bg-emerald-950/40 dark:text-emerald-300'
                        : 'text-stone-700 hover:bg-stone-50 dark:text-slate-300 dark:hover:bg-slate-800/60'
                    }`}
                  >
                    <div className="min-w-0 pr-2">
                      <div className="flex items-center gap-2">
                        <FileCode2 className="h-3.5 w-3.5 shrink-0 opacity-70" />
                        <span className="truncate text-sm font-medium">{file.name}</span>
                      </div>
                      <p className="mt-0.5 truncate font-mono text-[11px] text-stone-400 dark:text-slate-500">
                        {shortDir}
                      </p>
                    </div>
                    <span className="shrink-0 font-mono text-[11px] tabular-nums text-stone-400">
                      {file.category}
                    </span>
                  </button>
                );
              })
            )}
          </div>
        </aside>

        {/* Source Viewer */}
        <section className="overflow-hidden rounded-xl border border-stone-200 bg-white dark:border-slate-800 dark:bg-slate-900 lg:col-span-8">
          <div className="flex items-center justify-between gap-4 border-b border-stone-200 bg-stone-50 px-4 py-3 dark:border-slate-800 dark:bg-slate-900">
            <div className="flex min-w-0 items-center gap-2">
              <FolderTree className="h-4 w-4 shrink-0 text-[#128C7E]" />
              <span className="truncate font-mono text-xs font-medium text-stone-700 dark:text-slate-300">
                {selectedPath || 'Select a file'}
              </span>
            </div>
            <button
              onClick={handleCopy}
              disabled={!fileContent}
              className="inline-flex items-center gap-1.5 rounded-md border border-stone-200 bg-white px-3 py-1.5 text-xs font-medium text-stone-700 transition-colors hover:bg-stone-50 disabled:opacity-40 dark:border-slate-700 dark:bg-slate-800 dark:text-slate-200 whitespace-nowrap shrink-0"
            >
              {copied ? <Check className="h-3.5 w-3.5 text-emerald-600" /> : <Copy className="h-3.5 w-3.5" />}
              {copied ? 'Copied' : 'Copy Code'}
            </button>
          </div>

          <div className="max-h-[680px] overflow-auto bg-[#0F172A] p-4 font-mono text-xs leading-6 text-slate-200">
            {loadingFile ? (
              <div className="text-slate-400">Reading file...</div>
            ) : fileError ? (
              <div className="text-red-300">
                <p>Unable to read file ({fileError}).</p>
                <button
                  onClick={() => setReloadNonce((n) => n + 1)}
                  className="mt-3 inline-flex items-center gap-1.5 rounded-lg bg-[#128C7E] px-3 py-1.5 text-xs font-semibold text-white"
                >
                  <RefreshCw className="h-3.5 w-3.5" />
                  Retry
                </button>
              </div>
            ) : (
              <table className="w-full border-collapse">
                <tbody>
                  {lines.map((line, idx) => (
                    <tr key={idx} className="hover:bg-slate-800/50">
                      <td className="w-12 select-none pr-4 text-right tabular-nums text-slate-500">
                        {idx + 1}
                      </td>
                      <td className="whitespace-pre text-slate-100">{line || ' '}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            )}
          </div>
        </section>
      </div>
    </div>
  );
}
