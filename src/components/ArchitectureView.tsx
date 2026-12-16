import { Download, GitBranch, HardDrive, Network, ShieldCheck } from 'lucide-react';

interface Props {
  onOpenExplorer: () => void;
}

export function ArchitectureView({ onOpenExplorer }: Props) {
  const protocolSample = `{
  "type": "message",
  "roomId": "room_8f42a1",
  "messageId": "msg_94bc12",
  "sender": "usr_host01",
  "senderName": "Marcus (Host)",
  "avatarEmoji": "🛡️",
  "avatarColor": "#128C7E",
  "targetUserId": null,
  "content": "Welcome to DEA Labs offline LAN chat!",
  "time": 1734314700000,
  "replyTo": "msg_94bc01",
  "reactionEmoji": null
}`;

  const specs = [
    {
      label: 'Minimum SDK',
      value: 'API 24 (Android 7.0)',
    },
    {
      label: 'Target SDK',
      value: 'API 34 (Android 14)',
    },
    {
      label: 'Socket Port',
      value: 'TCP 5000 / UDP 5001',
    },
    {
      label: 'Local Storage',
      value: 'Room SQLite 2.6.1',
    },
  ];

  return (
    <div className="mx-auto max-w-[1200px] px-6 py-8 space-y-8">
      <div className="flex flex-wrap items-center justify-between gap-4 border-b border-stone-200 pb-6 dark:border-slate-800">
        <div>
          <h1 className="text-2xl font-bold tracking-tight text-stone-900 dark:text-slate-100">
            LAN Socket Architecture &amp; APK Release Pipeline
          </h1>
          <p className="mt-1 text-sm text-stone-500 dark:text-slate-400">
            Zero-internet peer-to-peer architecture using Java ServerSocket, Socket, Room, and GitHub Actions.
          </p>
        </div>

        <div className="flex items-center gap-3">
          <button
            onClick={onOpenExplorer}
            className="rounded-lg border border-stone-300 bg-white px-4 py-2 text-sm font-medium text-stone-800 transition-colors hover:bg-stone-50 dark:border-slate-700 dark:bg-slate-900 dark:text-slate-200 whitespace-nowrap shrink-0"
          >
            Browse Source Files
          </button>
          <a
            href="/api/download-zip"
            download="DEA-Labs-LAN-Chat-Android.zip"
            className="inline-flex items-center gap-2 rounded-lg bg-[#128C7E] px-4 py-2 text-sm font-semibold text-white transition-colors hover:bg-[#075E54] whitespace-nowrap shrink-0"
          >
            <Download className="h-4 w-4" />
            Download ZIP
          </a>
        </div>
      </div>

      {/* Spec Row */}
      <div className="grid grid-cols-2 gap-4 md:grid-cols-4">
        {specs.map((item) => (
          <div
            key={item.label}
            className="rounded-xl border border-stone-200 bg-white p-4 dark:border-slate-800 dark:bg-slate-900"
          >
            <p className="text-xs text-stone-500 dark:text-slate-400">{item.label}</p>
            <p className="mt-1 font-mono text-sm font-semibold tabular-nums text-stone-900 dark:text-slate-100">
              {item.value}
            </p>
          </div>
        ))}
      </div>

      {/* Core Subsystems */}
      <div className="grid grid-cols-1 gap-6 md:grid-cols-2">
        <div className="rounded-xl border border-stone-200 bg-white p-6 dark:border-slate-800 dark:bg-slate-900">
          <div className="flex items-center gap-2.5 text-stone-900 dark:text-slate-100">
            <Network className="h-5 w-5 text-[#128C7E]" />
            <h2 className="text-base font-semibold">01. Host &amp; Client Socket Topology</h2>
          </div>
          <p className="mt-2.5 text-sm leading-relaxed text-stone-600 dark:text-slate-300">
            The Host device runs <code className="text-[#128C7E]">ChatHostService</code> (Android Foreground Service) hosting a multi-threaded <code className="text-[#128C7E]">ServerSocket</code> on TCP port 5000 alongside a UDP discovery responder on port 5001. Client phones auto-scan the local Wi-Fi or Android Hotspot subnet (<code className="font-mono">192.168.43.1</code>) or scan the Host QR payload (<code className="font-mono">dealabs://join?...</code>) to establish persistent <code className="font-mono">Socket</code> streams with exponential-backoff auto-reconnect.
          </p>
        </div>

        <div className="rounded-xl border border-stone-200 bg-white p-6 dark:border-slate-800 dark:bg-slate-900">
          <div className="flex items-center gap-2.5 text-stone-900 dark:text-slate-100">
            <ShieldCheck className="h-5 w-5 text-[#128C7E]" />
            <h2 className="text-base font-semibold">02. Private Routing &amp; Group Broadcast</h2>
          </div>
          <p className="mt-2.5 text-sm leading-relaxed text-stone-600 dark:text-slate-300">
            Every group text, reaction, edit, delete, pin, image, voice note, and file packet is broadcast by <code className="text-[#128C7E]">ChatServer</code> to connected peers. Packets with <code className="font-mono">type: &quot;private_message&quot;</code> or <code className="font-mono">&quot;ack&quot;</code> inspect <code className="font-mono">targetUserId</code> and route exclusively to the target client socket without leaking to the group room.
          </p>
        </div>

        <div className="rounded-xl border border-stone-200 bg-white p-6 dark:border-slate-800 dark:bg-slate-900">
          <div className="flex items-center gap-2.5 text-stone-900 dark:text-slate-100">
            <HardDrive className="h-5 w-5 text-[#128C7E]" />
            <h2 className="text-base font-semibold">03. Room SQLite Offline Persistence</h2>
          </div>
          <p className="mt-2.5 text-sm leading-relaxed text-stone-600 dark:text-slate-300">
            All messages, reactions, pinned messages, peers, blocked users, and recent chat rooms are persisted locally via <code className="text-[#128C7E]">ChatDatabase</code>, <code className="text-[#128C7E]">MessageDao</code>, <code className="text-[#128C7E]">UserDao</code>, and <code className="text-[#128C7E]">ChatRoomDao</code>. Reactive <code className="font-mono">LiveData</code> streams update RecyclerViews immediately on LAN receipt.
          </p>
        </div>

        <div className="rounded-xl border border-stone-200 bg-white p-6 dark:border-slate-800 dark:bg-slate-900">
          <div className="flex items-center gap-2.5 text-stone-900 dark:text-slate-100">
            <GitBranch className="h-5 w-5 text-[#128C7E]" />
            <h2 className="text-base font-semibold">04. GitHub Actions APK Workflows</h2>
          </div>
          <p className="mt-2.5 text-sm leading-relaxed text-stone-600 dark:text-slate-300">
            Includes <code className="font-mono">.github/workflows/build.yml</code> (builds Debug APK with JDK 17 + Gradle on every push to <code className="font-mono">main</code> and uploads artifact) and <code className="font-mono">.github/workflows/release.yml</code> (builds Release APK on <code className="font-mono">v*</code> tags and attaches the signed/unsigned APK to a GitHub Release).
          </p>
        </div>
      </div>

      {/* JSON Protocol Specification */}
      <div className="overflow-hidden rounded-xl border border-stone-200 bg-white dark:border-slate-800 dark:bg-slate-900">
        <div className="border-b border-stone-200 px-5 py-3.5 dark:border-slate-800">
          <h3 className="text-sm font-semibold text-stone-900 dark:text-slate-100">
            JSON Socket Wire Protocol (MessageProtocol.java)
          </h3>
        </div>
        <pre className="overflow-x-auto bg-[#0F172A] p-5 font-mono text-xs leading-6 text-emerald-300">
          {protocolSample}
        </pre>
      </div>
    </div>
  );
}
