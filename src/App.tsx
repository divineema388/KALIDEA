import { useMemo, useState } from 'react';
import {
  Bell,
  CheckCheck,
  Download,
  MessageSquare,
  Radio,
  Send,
  Smartphone,
  Terminal,
  UserPlus,
  UserMinus,
} from 'lucide-react';
import { ArchitectureView } from './components/ArchitectureView';
import { CodeExplorer } from './components/CodeExplorer';
import { PhoneSimulator } from './components/PhoneSimulator';
import {
  AppScreen,
  AppSettings,
  ChatMessage,
  ChatRoomSummary,
  LocalNotificationBanner,
  PeerUser,
  ProtocolLogPacket,
} from './types/lanChat';

type WorkspaceTab = 'simulator' | 'architecture' | 'explorer';

const INITIAL_PEERS: PeerUser[] = [
  {
    userId: 'usr_elena',
    displayName: 'Elena Rivera',
    avatarEmoji: '🦊',
    avatarColor: '#2563EB',
    about: 'Connected via Wi-Fi Hotspot',
    ipAddress: '192.168.43.18',
    online: true,
    typing: false,
    blocked: false,
    lastSeen: Date.now() - 120000,
    unreadPrivateCount: 0,
  },
  {
    userId: 'usr_devon',
    displayName: 'Devon Brooks',
    avatarEmoji: '🚀',
    avatarColor: '#7C3AED',
    about: 'Offline LAN node ready',
    ipAddress: '192.168.43.24',
    online: true,
    typing: false,
    blocked: false,
    lastSeen: Date.now() - 360000,
    unreadPrivateCount: 0,
  },
  {
    userId: 'usr_sam',
    displayName: 'Sam Patel',
    avatarEmoji: '🎧',
    avatarColor: '#D97706',
    about: 'Field Ops Lead',
    ipAddress: '192.168.43.31',
    online: false,
    typing: false,
    blocked: false,
    lastSeen: Date.now() - 1800000,
    unreadPrivateCount: 0,
  },
];

const now = Date.now();

const INITIAL_MESSAGES: ChatMessage[] = [
  {
    id: 'msg_sys_1',
    roomId: 'room_alpha',
    senderId: 'system',
    senderName: 'System',
    senderEmoji: '📡',
    senderColor: '#128C7E',
    type: 'system',
    content: 'Elena Rivera joined',
    timestamp: now - 86400000,
    status: 'seen',
    reactions: [],
  },
  {
    id: 'msg_1',
    roomId: 'room_alpha',
    senderId: 'usr_elena',
    senderName: 'Elena Rivera',
    senderEmoji: '🦊',
    senderColor: '#2563EB',
    type: 'message',
    content: 'Connected to your hotspot! No SIM or internet needed — latency is instant.',
    timestamp: now - 86340000,
    status: 'seen',
    reactions: [{ emoji: '🔥', userId: 'usr_local', userName: 'You' }],
  },
  {
    id: 'msg_2',
    roomId: 'room_alpha',
    senderId: 'usr_local',
    senderName: 'Marcus Chen',
    senderEmoji: '🛡️',
    senderColor: '#128C7E',
    type: 'message',
    content: 'Awesome! ServerSocket is listening on port 5000. Tap any member icon above for 1-on-1 private chat.',
    timestamp: now - 300000,
    status: 'seen',
    pinned: true,
    reactions: [{ emoji: '👍', userId: 'usr_elena', userName: 'Elena Rivera' }],
  },
  {
    id: 'msg_3',
    roomId: 'room_alpha',
    senderId: 'usr_devon',
    senderName: 'Devon Brooks',
    senderEmoji: '🚀',
    senderColor: '#7C3AED',
    type: 'voice',
    content: 'Voice note',
    voiceDurationSec: 8,
    timestamp: now - 120000,
    replyToId: 'msg_2',
    replyToSender: 'Marcus Chen',
    replyToContent: 'ServerSocket is listening on port 5000.',
    status: 'delivered',
    reactions: [],
  },
];

const INITIAL_ROOMS: ChatRoomSummary[] = [
  {
    roomId: 'room_alpha',
    roomName: 'Field Team Alpha',
    hostIp: '192.168.43.1',
    port: 5000,
    roomCode: 'DEA-4821',
    isPrivate: false,
    lastMessage: 'Devon Brooks: Voice note (0:08)',
    lastMessageTime: now - 120000,
    unreadCount: 0,
    isHostedByMe: true,
  },
  {
    roomId: 'priv_usr_elena',
    roomName: 'Elena Rivera',
    hostIp: '192.168.43.18',
    port: 5000,
    roomCode: 'PRIVATE',
    isPrivate: true,
    peerUserId: 'usr_elena',
    lastMessage: 'Let me know when you push the APK!',
    lastMessageTime: now - 600000,
    unreadCount: 1,
    isHostedByMe: false,
  },
];

const INITIAL_PRIVATE_MSG: ChatMessage = {
  id: 'pmsg_1',
  roomId: 'priv_usr_elena',
  senderId: 'usr_elena',
  senderName: 'Elena Rivera',
  senderEmoji: '🦊',
  senderColor: '#2563EB',
  targetUserId: 'usr_local',
  type: 'private_message',
  content: 'Let me know when you push the APK!',
  timestamp: now - 600000,
  status: 'delivered',
  reactions: [],
};

export default function App() {
  const [workspaceTab, setWorkspaceTab] = useState<WorkspaceTab>('simulator');
  const [screen, setScreen] = useState<AppScreen>('splash');

  const [localUser, setLocalUser] = useState<PeerUser>({
    userId: 'usr_local',
    displayName: 'Marcus Chen',
    avatarEmoji: '🛡️',
    avatarColor: '#128C7E',
    about: "Hey there! I'm using DEA Labs LAN Chat",
    ipAddress: '192.168.43.1',
    online: true,
    typing: false,
    blocked: false,
    lastSeen: Date.now(),
    unreadPrivateCount: 0,
  });

  const [settings, setSettings] = useState<AppSettings>({
    darkMode: false,
    wallpaperIndex: 0,
    bubbleColor: '#DCF8C6',
    fontSize: 'medium',
    notificationsEnabled: true,
    notifSound: true,
    notifVibrate: true,
    notifPreview: true,
    notifPrivate: true,
    notifGroup: true,
    enterToSend: true,
    showTime: true,
    readReceipts: true,
    autoDownloadImages: true,
    showOnlineStatus: true,
    showTypingIndicator: true,
  });

  const [peers, setPeers] = useState<PeerUser[]>(INITIAL_PEERS);
  const [rooms, setRooms] = useState<ChatRoomSummary[]>(INITIAL_ROOMS);
  const [activeRoomId, setActiveRoomId] = useState('room_alpha');
  const [activePrivatePeerId, setActivePrivatePeerId] = useState<string | null>(null);
  const [messages, setMessages] = useState<ChatMessage[]>([...INITIAL_MESSAGES, INITIAL_PRIVATE_MSG]);

  const [isHosting, setIsHosting] = useState(true);
  const [hostRoomName, setHostRoomName] = useState('Field Team Alpha');
  const [hostPassword, setHostPassword] = useState('');
  const [hostIp] = useState('192.168.43.1');
  const [hostPort] = useState(5000);
  const [roomCode] = useState('DEA-4821');
  const [isConnected, setIsConnected] = useState(true);
  const [connectionLabel, setConnectionLabel] = useState('Connected');

  const [notificationBanner, setNotificationBanner] = useState<LocalNotificationBanner | null>(null);
  const [packetLogs, setPacketLogs] = useState<ProtocolLogPacket[]>([
    {
      id: 'log_init',
      direction: 'IN',
      timestamp: '9:23 PM',
      json: JSON.stringify({
        type: 'join',
        sender: 'usr_elena',
        senderName: 'Elena Rivera',
        time: now - 86400000,
      }),
    },
  ]);

  // Peer B Simulator controls
  const [simPeerId, setSimPeerId] = useState('usr_elena');
  const [simPeerText, setSimPeerText] = useState('');

  const simPeer = useMemo(() => peers.find((p) => p.userId === simPeerId) || peers[0], [peers, simPeerId]);

  const appendPacketLog = (direction: 'OUT' | 'IN', packetObj: Record<string, unknown>) => {
    const entry: ProtocolLogPacket = {
      id: `pkt_${Date.now()}_${Math.random().toString(36).slice(2, 6)}`,
      direction,
      timestamp: new Date().toLocaleTimeString([], { hour: 'numeric', minute: '2-digit', second: '2-digit' }),
      json: JSON.stringify(packetObj),
    };
    setPacketLogs((prev) => [entry, ...prev].slice(0, 30));
  };

  const triggerNotification = (
    sender: PeerUser,
    preview: string,
    isPrivate: boolean,
    targetId: string,
    roomName?: string
  ) => {
    if (!settings.notificationsEnabled) return;
    if (isPrivate && !settings.notifPrivate) return;
    if (!isPrivate && !settings.notifGroup) return;

    setNotificationBanner({
      id: `notif_${Date.now()}`,
      senderName: sender.displayName,
      senderEmoji: sender.avatarEmoji,
      preview,
      isPrivate,
      targetId,
      roomName,
    });
  };

  const handleSendMessage: React.ComponentProps<typeof PhoneSimulator>['onSendMessage'] = (payload) => {
    const msgId = `msg_${Date.now().toString(36)}`;
    const newMsg: ChatMessage = {
      id: msgId,
      roomId: payload.roomId,
      senderId: localUser.userId,
      senderName: localUser.displayName,
      senderEmoji: localUser.avatarEmoji,
      senderColor: localUser.avatarColor,
      targetUserId: payload.targetUserId,
      type: payload.type || 'message',
      content: payload.content,
      imageUrl: payload.imageUrl,
      fileName: payload.fileName,
      fileSize: payload.fileSize,
      voiceDurationSec: payload.voiceDurationSec,
      timestamp: Date.now(),
      replyToId: payload.replyTo?.id,
      replyToSender: payload.replyTo?.senderName,
      replyToContent: payload.replyTo?.content,
      status: 'sent',
      reactions: [],
    };

    setMessages((prev) => [...prev, newMsg]);
    setRooms((prev) =>
      prev.map((r) =>
        r.roomId === payload.roomId
          ? { ...r, lastMessage: `You: ${payload.content}`, lastMessageTime: newMsg.timestamp }
          : r
      )
    );

    appendPacketLog('OUT', {
      type: newMsg.type,
      roomId: newMsg.roomId,
      messageId: newMsg.id,
      sender: localUser.userId,
      content: newMsg.content,
      replyTo: newMsg.replyToId || null,
      time: newMsg.timestamp,
    });

    // Simulate LAN Socket ACK transitions: sent -> delivered -> seen
    setTimeout(() => {
      setMessages((prev) =>
        prev.map((m) => (m.id === msgId ? { ...m, status: 'delivered' } : m))
      );
    }, 450);

    setTimeout(() => {
      setMessages((prev) => prev.map((m) => (m.id === msgId ? { ...m, status: 'seen' } : m)));
    }, 1200);
  };

  const handleEditMessage = (msgId: string, newContent: string) => {
    setMessages((prev) =>
      prev.map((m) => (m.id === msgId ? { ...m, content: newContent, edited: true } : m))
    );
    appendPacketLog('OUT', {
      type: 'edit',
      messageId: msgId,
      content: newContent,
      time: Date.now(),
    });
  };

  const handleDeleteMessage = (msgId: string, forEveryone: boolean) => {
    setMessages((prev) =>
      prev.map((m) => {
        if (m.id !== msgId) return m;
        return forEveryone
          ? { ...m, deletedForEveryone: true, content: 'This message was deleted' }
          : { ...m, deletedForMe: true };
      })
    );
    if (forEveryone) {
      appendPacketLog('OUT', { type: 'delete', messageId: msgId, time: Date.now() });
    }
  };

  const handleTogglePin = (msgId: string) => {
    setMessages((prev) =>
      prev.map((m) => (m.id === msgId ? { ...m, pinned: !m.pinned } : m))
    );
    appendPacketLog('OUT', { type: 'pin', messageId: msgId, time: Date.now() });
  };

  const handleToggleReaction = (msgId: string, emoji: string, actor?: PeerUser) => {
    const user = actor || localUser;
    setMessages((prev) =>
      prev.map((m) => {
        if (m.id !== msgId) return m;
        const existingSame = m.reactions.find(
          (r) => r.userId === user.userId && r.emoji === emoji
        );
        let next = m.reactions.filter((r) => r.userId !== user.userId);
        if (!existingSame) {
          next = [...next, { emoji, userId: user.userId, userName: actor ? actor.displayName : 'You' }];
        }
        return { ...m, reactions: next };
      })
    );
    appendPacketLog(actor ? 'IN' : 'OUT', {
      type: 'reaction',
      messageId: msgId,
      sender: user.userId,
      reactionEmoji: emoji,
      time: Date.now(),
    });
  };

  const handleForwardMessage = (msg: ChatMessage, targetId: string, isPrivate: boolean) => {
    const roomId = isPrivate ? `priv_${targetId}` : activeRoomId;
    handleSendMessage({
      roomId,
      content: `↪ Forwarded: ${msg.content}`,
      type: isPrivate ? 'private_message' : 'message',
      targetUserId: isPrivate ? targetId : undefined,
    });
  };

  const handleStartHosting = (roomName: string, password: string) => {
    setIsHosting(true);
    setHostRoomName(roomName);
    setHostPassword(password);
    setIsConnected(true);
    setConnectionLabel('Connected');

    const newRoomId = activeRoomId || 'room_alpha';
    setRooms((prev) => {
      const exists = prev.some((r) => r.roomId === newRoomId);
      if (exists) {
        return prev.map((r) => (r.roomId === newRoomId ? { ...r, roomName } : r));
      }
      return [
        {
          roomId: newRoomId,
          roomName,
          hostIp,
          port: hostPort,
          roomCode,
          password,
          isPrivate: false,
          lastMessage: `Hosting on ${hostIp}:${hostPort}`,
          lastMessageTime: Date.now(),
          unreadCount: 0,
          isHostedByMe: true,
        },
        ...prev,
      ];
    });
  };

  const handleJoinRoom = (ip: string, port: number, roomName: string, password: string) => {
    setIsHosting(false);
    setIsConnected(false);
    setConnectionLabel('Waiting for connection...');

    appendPacketLog('OUT', {
      type: 'join',
      sender: localUser.userId,
      senderName: localUser.displayName,
      hostIp: ip,
      port,
      password: password ? '***' : '',
    });

    setTimeout(() => {
      setIsConnected(true);
      setConnectionLabel('Connected');
      setRooms((prev) =>
        prev.map((r) => (r.roomId === activeRoomId ? { ...r, roomName, hostIp: ip, port } : r))
      );
    }, 600);
  };

  const handleOpenPrivateChat = (peerId: string) => {
    setActivePrivatePeerId(peerId);
    setRooms((prev) =>
      prev.map((r) => (r.peerUserId === peerId ? { ...r, unreadCount: 0 } : r))
    );
    setScreen('private_chat');
  };

  // Peer B Simulation Actions
  const sendPeerMessage = (isPrivate: boolean) => {
    if (simPeer.blocked) return;
    const text =
      simPeerText.trim() ||
      (isPrivate
        ? 'Hey! Checking in over 1-on-1 LAN private socket.'
        : 'Testing live group broadcast on port 5000!');
    const msgId = `peer_${Date.now().toString(36)}`;
    const roomId = isPrivate ? `priv_${simPeer.userId}` : activeRoomId;

    const incoming: ChatMessage = {
      id: msgId,
      roomId,
      senderId: simPeer.userId,
      senderName: simPeer.displayName,
      senderEmoji: simPeer.avatarEmoji,
      senderColor: simPeer.avatarColor,
      targetUserId: isPrivate ? localUser.userId : undefined,
      type: isPrivate ? 'private_message' : 'message',
      content: text,
      timestamp: Date.now(),
      status: 'delivered',
      reactions: [],
    };

    setMessages((prev) => [...prev, incoming]);
    setSimPeerText('');

    const isViewingTarget =
      (isPrivate && screen === 'private_chat' && activePrivatePeerId === simPeer.userId) ||
      (!isPrivate && screen === 'chat');

    setRooms((prev) => {
      const exists = prev.some((r) => r.roomId === roomId);
      const updated = prev.map((r) =>
        r.roomId === roomId
          ? {
              ...r,
              lastMessage: isPrivate ? text : `${simPeer.displayName}: ${text}`,
              lastMessageTime: incoming.timestamp,
              unreadCount: isViewingTarget ? 0 : r.unreadCount + 1,
            }
          : r
      );
      if (exists) return updated;
      return [
        {
          roomId,
          roomName: simPeer.displayName,
          hostIp: simPeer.ipAddress,
          port: 5000,
          roomCode: 'PRIVATE',
          isPrivate: true,
          peerUserId: simPeer.userId,
          lastMessage: text,
          lastMessageTime: incoming.timestamp,
          unreadCount: isViewingTarget ? 0 : 1,
          isHostedByMe: false,
        },
        ...updated,
      ];
    });

    appendPacketLog('IN', {
      type: incoming.type,
      roomId,
      messageId: msgId,
      sender: simPeer.userId,
      senderName: simPeer.displayName,
      targetUserId: incoming.targetUserId || null,
      content: text,
      time: incoming.timestamp,
    });

    if (!isViewingTarget) {
      triggerNotification(
        simPeer,
        text,
        isPrivate,
        isPrivate ? simPeer.userId : activeRoomId,
        isPrivate ? undefined : hostRoomName
      );
    }
  };

  const togglePeerOnline = () => {
    const nextOnline = !simPeer.online;
    setPeers((prev) =>
      prev.map((p) =>
        p.userId === simPeer.userId
          ? { ...p, online: nextOnline, lastSeen: Date.now(), typing: false }
          : p
      )
    );
    const sysMsg: ChatMessage = {
      id: `sys_${Date.now()}`,
      roomId: activeRoomId,
      senderId: 'system',
      senderName: 'System',
      senderEmoji: '📡',
      senderColor: '#128C7E',
      type: 'system',
      content: `${simPeer.displayName} ${nextOnline ? 'joined' : 'left'}`,
      timestamp: Date.now(),
      status: 'seen',
      reactions: [],
    };
    setMessages((prev) => [...prev, sysMsg]);
    appendPacketLog('IN', {
      type: nextOnline ? 'join' : 'leave',
      sender: simPeer.userId,
      senderName: simPeer.displayName,
      time: sysMsg.timestamp,
    });
  };

  const togglePeerTyping = () => {
    const nextTyping = !simPeer.typing;
    setPeers((prev) =>
      prev.map((p) => (p.userId === simPeer.userId ? { ...p, typing: nextTyping } : p))
    );
    appendPacketLog('IN', {
      type: 'typing',
      sender: simPeer.userId,
      senderName: simPeer.displayName,
      typing: nextTyping,
    });
  };

  const quickJumpScreens: Array<{ id: AppScreen; label: string }> = [
    { id: 'splash', label: 'Splash' },
    { id: 'setup', label: 'Setup' },
    { id: 'home', label: 'Home' },
    { id: 'host', label: 'Host' },
    { id: 'join', label: 'Join' },
    { id: 'chat', label: 'Group Chat' },
    { id: 'settings', label: 'Settings' },
  ];

  return (
    <div className="min-h-screen bg-stone-50 text-stone-900 dark:bg-slate-950 dark:text-slate-100">
      {/* Top Bar Contract: 3 zones separated by gap-8 */}
      <header className="sticky top-0 z-30 border-b border-stone-200 bg-white/95 backdrop-blur-md dark:border-slate-800 dark:bg-slate-950/95">
        <div className="mx-auto flex max-w-[1440px] items-center justify-between gap-8 px-6 py-3.5">
          {/* Zone 1: Single-element wordmark */}
          <a
            href="#top"
            onClick={(e) => {
              e.preventDefault();
              setWorkspaceTab('simulator');
            }}
            className="text-lg font-bold tracking-tight text-stone-900 dark:text-white whitespace-nowrap shrink-0"
          >
            DEA Labs LAN Chat
          </a>

          {/* Zone 2: Clean text navigation links */}
          <nav className="hidden items-center gap-7 text-sm font-medium text-stone-600 dark:text-slate-300 md:flex">
            <button
              onClick={() => setWorkspaceTab('simulator')}
              className={`transition-colors hover:text-[#075E54] whitespace-nowrap shrink-0 ${
                workspaceTab === 'simulator'
                  ? 'font-semibold text-[#128C7E] underline underline-offset-8'
                  : ''
              }`}
            >
              Interactive Simulator
            </button>
            <button
              onClick={() => setWorkspaceTab('architecture')}
              className={`transition-colors hover:text-[#075E54] whitespace-nowrap shrink-0 ${
                workspaceTab === 'architecture'
                  ? 'font-semibold text-[#128C7E] underline underline-offset-8'
                  : ''
              }`}
            >
              Architecture &amp; CI
            </button>
            <button
              onClick={() => setWorkspaceTab('explorer')}
              className={`transition-colors hover:text-[#075E54] whitespace-nowrap shrink-0 ${
                workspaceTab === 'explorer'
                  ? 'font-semibold text-[#128C7E] underline underline-offset-8'
                  : ''
              }`}
            >
              Android Source Code
            </button>
          </nav>

          {/* Zone 3: 1 primary CTA */}
          <div className="flex items-center shrink-0">
            <a
              href="/api/download-zip"
              download="DEA-Labs-LAN-Chat-Android.zip"
              className="inline-flex items-center gap-2 rounded-lg bg-[#128C7E] px-4 py-2 text-xs font-semibold text-white transition-colors hover:bg-[#075E54] whitespace-nowrap shrink-0"
            >
              <Download className="h-3.5 w-3.5" />
              Download Android ZIP
            </a>
          </div>
        </div>
      </header>

      {/* Mobile Workspace Switcher */}
      <div className="flex border-b border-stone-200 bg-white px-4 py-2 dark:border-slate-800 dark:bg-slate-900 md:hidden">
        <div className="flex w-full gap-1 rounded-lg bg-stone-100 p-1 dark:bg-slate-800">
          {(
            [
              ['simulator', 'Simulator'],
              ['architecture', 'Architecture'],
              ['explorer', 'Source Code'],
            ] as const
          ).map(([id, label]) => (
            <button
              key={id}
              onClick={() => setWorkspaceTab(id)}
              className={`flex-1 rounded-md py-1.5 text-xs font-medium ${
                workspaceTab === id ? 'bg-white shadow-xs dark:bg-slate-700' : 'text-stone-500'
              }`}
            >
              {label}
            </button>
          ))}
        </div>
      </div>

      {/* Main Content */}
      {workspaceTab === 'simulator' && (
        <main className="mx-auto max-w-[1400px] px-6 py-8">
          {/* Quick Screen Jump Strip */}
          <div className="mb-6 flex flex-wrap items-center justify-between gap-4 border-b border-stone-200 pb-5 dark:border-slate-800">
            <div>
              <h1 className="text-2xl font-bold tracking-tight text-stone-900 dark:text-white">
                Offline Android LAN Messenger Workbench
              </h1>
              <p className="mt-1 text-sm text-stone-500 dark:text-slate-400">
                <span>Package: com.dealabs.landchat</span>
                <span className="mx-2" aria-hidden="true">·</span>
                <span>Java + XML + ServerSocket :5000 + Room SQLite</span>
              </p>
            </div>

            <div className="flex flex-wrap items-center gap-1 rounded-lg bg-stone-200/70 p-1 dark:bg-slate-800">
              {quickJumpScreens.map((item) => (
                <button
                  key={item.id}
                  onClick={() => setScreen(item.id)}
                  className={`rounded-md px-3 py-1.5 text-xs font-medium transition-colors whitespace-nowrap shrink-0 ${
                    screen === item.id
                      ? 'bg-white text-stone-900 shadow-xs dark:bg-slate-700 dark:text-white'
                      : 'text-stone-600 hover:text-stone-900 dark:text-slate-300'
                  }`}
                >
                  {item.label}
                </button>
              ))}
            </div>
          </div>

          <div className="grid grid-cols-1 items-start gap-8 lg:grid-cols-12">
            {/* Left: Interactive Phone A */}
            <div className="flex flex-col items-center lg:col-span-5">
              <PhoneSimulator
                screen={screen}
                setScreen={setScreen}
                localUser={localUser}
                onUpdateLocalUser={setLocalUser}
                settings={settings}
                onUpdateSettings={setSettings}
                peers={peers}
                onToggleBlockPeer={(uid) =>
                  setPeers((prev) =>
                    prev.map((p) => (p.userId === uid ? { ...p, blocked: !p.blocked } : p))
                  )
                }
                rooms={rooms}
                activeRoomId={activeRoomId}
                onSelectRoom={(rid) => {
                  setActiveRoomId(rid);
                  setRooms((prev) =>
                    prev.map((r) => (r.roomId === rid ? { ...r, unreadCount: 0 } : r))
                  );
                }}
                activePrivatePeerId={activePrivatePeerId}
                onOpenPrivateChat={handleOpenPrivateChat}
                messages={messages}
                onSendMessage={handleSendMessage}
                onEditMessage={handleEditMessage}
                onDeleteMessage={handleDeleteMessage}
                onTogglePin={handleTogglePin}
                onToggleReaction={(id, emoji) => handleToggleReaction(id, emoji)}
                onForwardMessage={handleForwardMessage}
                onClearHistory={() => setMessages([])}
                isHosting={isHosting}
                hostRoomName={hostRoomName}
                hostPassword={hostPassword}
                hostPort={hostPort}
                hostIp={hostIp}
                roomCode={roomCode}
                onStartHosting={handleStartHosting}
                onJoinRoom={handleJoinRoom}
                connectionLabel={connectionLabel}
                isConnected={isConnected}
                notificationBanner={notificationBanner}
                onDismissNotification={() => setNotificationBanner(null)}
              />
            </div>

            {/* Right: Peer Device B Simulator + Live Socket Protocol Stream */}
            <div className="space-y-6 lg:col-span-7">
              {/* Peer Device Simulator Card */}
              <section className="rounded-2xl border border-stone-200 bg-white p-6 dark:border-slate-800 dark:bg-slate-900">
                <div className="flex flex-wrap items-center justify-between gap-3 border-b border-stone-100 pb-4 dark:border-slate-800">
                  <div className="flex items-center gap-2.5">
                    <Smartphone className="h-5 w-5 text-[#128C7E]" />
                    <div>
                      <h2 className="text-base font-bold">Peer Device Simulator (LAN Socket Client)</h2>
                      <p className="text-xs text-stone-500 dark:text-slate-400">
                        Simulate a second Android phone connected to {hostIp}:{hostPort} to test live group broadcast, private 1-on-1 chat, reactions, and push notifications.
                      </p>
                    </div>
                  </div>
                </div>

                {/* Select Remote Peer */}
                <div className="mt-4 flex flex-wrap items-center gap-2">
                  <span className="text-xs font-semibold text-stone-500">Active Peer:</span>
                  {peers.map((p) => (
                    <button
                      key={p.userId}
                      onClick={() => setSimPeerId(p.userId)}
                      className={`flex items-center gap-1.5 rounded-lg border px-3 py-1.5 text-xs font-medium transition-colors ${
                        simPeerId === p.userId
                          ? 'border-[#128C7E] bg-emerald-50 text-[#075E54] dark:bg-emerald-950/50 dark:text-emerald-300'
                          : 'border-stone-200 hover:bg-stone-50 dark:border-slate-700 dark:hover:bg-slate-800'
                      }`}
                    >
                      <span>{p.avatarEmoji}</span>
                      <span>{p.displayName}</span>
                      <span className="font-mono text-[10px] text-stone-400">{p.ipAddress}</span>
                    </button>
                  ))}
                </div>

                {/* Peer Message Input & Send Controls */}
                <div className="mt-4 flex flex-col gap-3 sm:flex-row">
                  <input
                    type="text"
                    value={simPeerText}
                    onChange={(e) => setSimPeerText(e.target.value)}
                    placeholder={`Type a message as ${simPeer.displayName}...`}
                    className="flex-1 rounded-xl border border-stone-200 bg-stone-50 px-3.5 py-2.5 text-sm focus:border-[#128C7E] focus:outline-none dark:border-slate-700 dark:bg-slate-800"
                  />
                  <button
                    onClick={() => sendPeerMessage(false)}
                    disabled={!simPeer.online}
                    className="inline-flex items-center justify-center gap-1.5 rounded-xl bg-[#128C7E] px-4 py-2.5 text-xs font-semibold text-white transition-colors hover:bg-[#075E54] disabled:opacity-40 whitespace-nowrap shrink-0"
                  >
                    <Send className="h-3.5 w-3.5" />
                    Send to Group
                  </button>
                  <button
                    onClick={() => sendPeerMessage(true)}
                    disabled={!simPeer.online}
                    className="inline-flex items-center justify-center gap-1.5 rounded-xl border border-[#128C7E] px-4 py-2.5 text-xs font-semibold text-[#128C7E] transition-colors hover:bg-emerald-50 disabled:opacity-40 dark:hover:bg-emerald-950/40 whitespace-nowrap shrink-0"
                  >
                    <MessageSquare className="h-3.5 w-3.5" />
                    Send Private DM
                  </button>
                </div>

                {/* Peer State Toggles */}
                <div className="mt-4 flex flex-wrap gap-2 pt-2">
                  <button
                    onClick={togglePeerOnline}
                    className="inline-flex items-center gap-1.5 rounded-lg border border-stone-200 px-3 py-1.5 text-xs font-medium hover:bg-stone-50 dark:border-slate-700 dark:hover:bg-slate-800"
                  >
                    {simPeer.online ? (
                      <>
                        <UserMinus className="h-3.5 w-3.5 text-red-500" />
                        Simulate Leave Room
                      </>
                    ) : (
                      <>
                        <UserPlus className="h-3.5 w-3.5 text-emerald-600" />
                        Simulate Join Room
                      </>
                    )}
                  </button>

                  <button
                    onClick={togglePeerTyping}
                    disabled={!simPeer.online}
                    className={`inline-flex items-center gap-1.5 rounded-lg border px-3 py-1.5 text-xs font-medium disabled:opacity-40 ${
                      simPeer.typing
                        ? 'border-[#128C7E] bg-emerald-50 text-[#075E54] dark:bg-emerald-950/50 dark:text-emerald-300'
                        : 'border-stone-200 hover:bg-stone-50 dark:border-slate-700 dark:hover:bg-slate-800'
                    }`}
                  >
                    <Radio className="h-3.5 w-3.5" />
                    {simPeer.typing ? 'Stop Typing Indicator' : 'Simulate Typing...'}
                  </button>

                  <button
                    onClick={() => {
                      const last = [...messages]
                        .reverse()
                        .find((m) => m.type !== 'system' && !m.deletedForEveryone);
                      if (last) handleToggleReaction(last.id, '🔥', simPeer);
                    }}
                    className="inline-flex items-center gap-1.5 rounded-lg border border-stone-200 px-3 py-1.5 text-xs font-medium hover:bg-stone-50 dark:border-slate-700 dark:hover:bg-slate-800"
                  >
                    <span>🔥</span>
                    Peer Reacts to Latest
                  </button>

                  <button
                    onClick={() => {
                      setMessages((prev) => prev.map((m) => ({ ...m, status: 'seen' })));
                    }}
                    className="inline-flex items-center gap-1.5 rounded-lg border border-stone-200 px-3 py-1.5 text-xs font-medium hover:bg-stone-50 dark:border-slate-700 dark:hover:bg-slate-800"
                  >
                    <CheckCheck className="h-3.5 w-3.5 text-[#34B7F1]" />
                    Mark All Seen (Blue Ticks)
                  </button>

                  <button
                    onClick={() => {
                      setScreen('home');
                      setTimeout(() => sendPeerMessage(true), 250);
                    }}
                    className="inline-flex items-center gap-1.5 rounded-lg border border-stone-200 px-3 py-1.5 text-xs font-medium hover:bg-stone-50 dark:border-slate-700 dark:hover:bg-slate-800"
                  >
                    <Bell className="h-3.5 w-3.5 text-amber-600" />
                    Test Background Notification
                  </button>
                </div>
              </section>

              {/* Live JSON Wire Protocol Log */}
              <section className="overflow-hidden rounded-2xl border border-stone-200 bg-white dark:border-slate-800 dark:bg-slate-900">
                <div className="flex items-center justify-between border-b border-stone-200 px-5 py-3.5 dark:border-slate-800">
                  <div className="flex items-center gap-2">
                    <Terminal className="h-4 w-4 text-[#128C7E]" />
                    <h3 className="text-sm font-semibold">
                      Live LAN Socket Packet Stream (MessageProtocol.java)
                    </h3>
                  </div>
                  <span className="font-mono text-xs tabular-nums text-stone-400">
                    TCP :{hostPort}
                  </span>
                </div>

                <div className="max-h-[340px] divide-y divide-slate-800 overflow-y-auto bg-[#0F172A] p-4 font-mono text-xs">
                  {packetLogs.map((pkt) => (
                    <div key={pkt.id} className="py-2 first:pt-0 last:pb-0">
                      <div className="flex items-center gap-2 text-[11px]">
                        <span
                          className={
                            pkt.direction === 'OUT' ? 'text-emerald-400 font-semibold' : 'text-sky-400 font-semibold'
                          }
                        >
                          {pkt.direction === 'OUT' ? 'TX →' : 'RX ←'}
                        </span>
                        <span className="tabular-nums text-slate-400">{pkt.timestamp}</span>
                      </div>
                      <pre className="mt-1 whitespace-pre-wrap break-all text-slate-200">
                        {pkt.json}
                      </pre>
                    </div>
                  ))}
                </div>
              </section>
            </div>
          </div>
        </main>
      )}

      {workspaceTab === 'architecture' && (
        <ArchitectureView onOpenExplorer={() => setWorkspaceTab('explorer')} />
      )}

      {workspaceTab === 'explorer' && <CodeExplorer />}
    </div>
  );
}
