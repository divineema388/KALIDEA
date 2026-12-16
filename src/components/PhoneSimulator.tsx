import React, { useEffect, useMemo, useRef, useState } from 'react';
import QRCode from 'qrcode';
import {
  ArrowLeft,
  Check,
  CheckCheck,
  Clock,
  Copy,
  Download,
  Edit3,
  FileText,
  Forward,
  HelpCircle,
  Image as ImageIcon,
  Lock,
  Mic,
  Paperclip,
  Pin,
  Play,
  Pause,
  QrCode,
  Radio,
  Search,
  Send,
  Settings,
  Share2,
  Shield,
  Smile,
  Trash2,
  User as UserIcon,
  Users,
  Wifi,
  X,
} from 'lucide-react';
import {
  AppScreen,
  AppSettings,
  ChatMessage,
  ChatRoomSummary,
  LocalNotificationBanner,
  PeerUser,
  ReactionItem,
} from '../types/lanChat';

const AVATAR_EMOJIS = ['😎', '🦊', '🚀', '🎧', '⚡', '🐼', '🛡️', '🔥'];
const AVATAR_COLORS = ['#128C7E', '#075E54', '#2563EB', '#7C3AED', '#D97706', '#DC2626'];
const QUICK_REACTIONS = ['❤️', '😂', '😮', '😢', '😡', '👍', '🔥'];
const STICKERS = ['👋 Hello!', '🔥 Let’s go!', '📡 LAN Online', '🎉 Awesome!', '👍 Copy that', '🛡️ Encrypted'];
const WALLPAPER_LABELS = ['Classic Doodle', 'Sage Mint', 'Slate Blueprint', 'Minimal Chalk', 'Night Doodle'];
const BUBBLE_COLORS = ['#DCF8C6', '#D1FAE5', '#DBEAFE', '#FEF3C7', '#FCE7F3'];

interface PhoneSimulatorProps {
  screen: AppScreen;
  setScreen: (s: AppScreen) => void;
  localUser: PeerUser;
  onUpdateLocalUser: (u: PeerUser) => void;
  settings: AppSettings;
  onUpdateSettings: (s: AppSettings) => void;
  peers: PeerUser[];
  onToggleBlockPeer: (userId: string) => void;
  rooms: ChatRoomSummary[];
  activeRoomId: string;
  onSelectRoom: (roomId: string) => void;
  activePrivatePeerId: string | null;
  onOpenPrivateChat: (peerId: string) => void;
  messages: ChatMessage[];
  onSendMessage: (payload: {
    roomId: string;
    content: string;
    type?: ChatMessage['type'];
    targetUserId?: string;
    replyTo?: ChatMessage | null;
    imageUrl?: string;
    fileName?: string;
    fileSize?: string;
    voiceDurationSec?: number;
  }) => void;
  onEditMessage: (msgId: string, newContent: string) => void;
  onDeleteMessage: (msgId: string, forEveryone: boolean) => void;
  onTogglePin: (msgId: string) => void;
  onToggleReaction: (msgId: string, emoji: string) => void;
  onForwardMessage: (msg: ChatMessage, targetId: string, isPrivate: boolean) => void;
  onClearHistory: () => void;
  isHosting: boolean;
  hostRoomName: string;
  hostPassword: string;
  hostPort: number;
  hostIp: string;
  roomCode: string;
  onStartHosting: (roomName: string, password: string) => void;
  onJoinRoom: (ip: string, port: number, roomName: string, password: string) => void;
  connectionLabel: string;
  isConnected: boolean;
  notificationBanner: LocalNotificationBanner | null;
  onDismissNotification: () => void;
}

function formatMsgTime(ts: number) {
  return new Date(ts).toLocaleTimeString([], { hour: 'numeric', minute: '2-digit' });
}

function getDateLabel(ts: number) {
  const d = new Date(ts);
  const now = new Date();
  if (d.toDateString() === now.toDateString()) return 'Today';
  const yest = new Date(now);
  yest.setDate(now.getDate() - 1);
  if (d.toDateString() === yest.toDateString()) return 'Yesterday';
  return d.toLocaleDateString([], { month: 'short', day: 'numeric', year: 'numeric' });
}

export function PhoneSimulator(props: PhoneSimulatorProps) {
  const {
    screen,
    setScreen,
    localUser,
    onUpdateLocalUser,
    settings,
    onUpdateSettings,
    peers,
    onToggleBlockPeer,
    rooms,
    activeRoomId,
    onSelectRoom,
    activePrivatePeerId,
    onOpenPrivateChat,
    messages,
    onSendMessage,
    onEditMessage,
    onDeleteMessage,
    onTogglePin,
    onToggleReaction,
    onForwardMessage,
    onClearHistory,
    isHosting,
    hostRoomName,
    hostPassword,
    hostPort,
    hostIp,
    roomCode,
    onStartHosting,
    onJoinRoom,
    connectionLabel,
    isConnected,
    notificationBanner,
    onDismissNotification,
  } = props;

  // Local UI state for sub-screens
  const [setupName, setSetupName] = useState(localUser.displayName);
  const [setupAbout, setSetupAbout] = useState(localUser.about);
  const [setupEmoji, setSetupEmoji] = useState(localUser.avatarEmoji);
  const [setupColor, setSetupColor] = useState(localUser.avatarColor);

  const [draftHostName, setDraftHostName] = useState(hostRoomName);
  const [draftHostPass, setDraftHostPass] = useState(hostPassword);
  const [qrDataUrl, setQrDataUrl] = useState('');
  const [showHotspotHelper, setShowHotspotHelper] = useState(false);

  const [joinIp, setJoinIp] = useState('192.168.43.1');
  const [joinPort, setJoinPort] = useState('5000');
  const [joinRoomName, setJoinRoomName] = useState('Field Team Alpha');
  const [joinPass, setJoinPass] = useState('');
  const [scanningLan, setScanningLan] = useState(false);
  const [discoveredHosts, setDiscoveredHosts] = useState<
    Array<{ ip: string; port: number; roomName: string; code: string; protected: boolean }>
  >([]);

  // Chat composer & sheets
  const [inputText, setInputText] = useState('');
  const [searchOpen, setSearchOpen] = useState(false);
  const [searchTerm, setSearchTerm] = useState('');
  const [replyingTo, setReplyingTo] = useState<ChatMessage | null>(null);
  const [editingMsg, setEditingMsg] = useState<ChatMessage | null>(null);
  const [actionMsg, setActionMsg] = useState<ChatMessage | null>(null);
  const [reactorsPopup, setReactorsPopup] = useState<{ emoji: string; items: ReactionItem[] } | null>(null);
  const [forwardMsg, setForwardMsg] = useState<ChatMessage | null>(null);
  const [showMembersSheet, setShowMembersSheet] = useState(false);
  const [showEmojiTray, setShowEmojiTray] = useState(false);
  const [emojiTab, setEmojiTab] = useState<'emoji' | 'stickers'>('emoji');
  const [showAttachMenu, setShowAttachMenu] = useState(false);
  const [fullscreenImage, setFullscreenImage] = useState<string | null>(null);
  const [isRecordingVoice, setIsRecordingVoice] = useState(false);
  const [recordSeconds, setRecordSeconds] = useState(0);
  const [playingVoiceId, setPlayingVoiceId] = useState<string | null>(null);
  const [toastMsg, setToastMsg] = useState<string | null>(null);

  const chatEndRef = useRef<HTMLDivElement>(null);
  const fileInputRef = useRef<HTMLInputElement>(null);
  const imageInputRef = useRef<HTMLInputElement>(null);

  const showToast = (msg: string) => {
    setToastMsg(msg);
    setTimeout(() => setToastMsg(null), 2000);
  };

  // Auto advance splash screen after 2s
  useEffect(() => {
    if (screen !== 'splash') return;
    const t = setTimeout(() => {
      setScreen('setup');
    }, 2000);
    return () => clearTimeout(t);
  }, [screen, setScreen]);

  // Generate QR code for Host screen
  useEffect(() => {
    const payload = `dealabs://join?ip=${hostIp}&port=${hostPort}&room=${encodeURIComponent(
      draftHostName || 'DEA LAN Room'
    )}&code=${roomCode}&pass=${encodeURIComponent(draftHostPass)}`;
    QRCode.toDataURL(payload, { width: 180, margin: 1 })
      .then(setQrDataUrl)
      .catch(() => {});
  }, [hostIp, hostPort, draftHostName, draftHostPass, roomCode]);

  // Voice recording timer
  useEffect(() => {
    if (!isRecordingVoice) return;
    const interval = setInterval(() => setRecordSeconds((s) => s + 1), 1000);
    return () => clearInterval(interval);
  }, [isRecordingVoice]);

  const currentRoom = rooms.find((r) => r.roomId === activeRoomId) || rooms[0];
  const activePeer = peers.find((p) => p.userId === activePrivatePeerId) || null;

  const visibleMessages = useMemo(() => {
    const list = messages.filter((m) => {
      if (m.deletedForMe) return false;
      if (screen === 'private_chat' && activePrivatePeerId) {
        return (
          m.type === 'private_message' &&
          ((m.senderId === localUser.userId && m.targetUserId === activePrivatePeerId) ||
            (m.senderId === activePrivatePeerId && m.targetUserId === localUser.userId))
        );
      }
      return m.roomId === activeRoomId && m.type !== 'private_message';
    });

    if (searchOpen && searchTerm.trim()) {
      const q = searchTerm.toLowerCase();
      return list.filter((m) => m.content.toLowerCase().includes(q) || m.senderName.toLowerCase().includes(q));
    }
    return list;
  }, [messages, screen, activePrivatePeerId, localUser.userId, activeRoomId, searchOpen, searchTerm]);

  const pinnedMessage = useMemo(() => {
    return visibleMessages.find((m) => m.pinned && !m.deletedForEveryone);
  }, [visibleMessages]);

  useEffect(() => {
    chatEndRef.current?.scrollIntoView({ behavior: 'smooth' });
  }, [visibleMessages.length, screen]);

  const typingPeers = useMemo(() => {
    if (screen === 'private_chat' && activePeer) {
      return activePeer.typing ? [activePeer] : [];
    }
    return peers.filter((p) => p.online && p.typing && !p.blocked);
  }, [peers, screen, activePeer]);

  const wallpaperClass = useMemo(() => {
    if (settings.darkMode || settings.wallpaperIndex === 4) return 'whatsapp-doodle-dark';
    if (settings.wallpaperIndex === 1) return 'wallpaper-sage';
    if (settings.wallpaperIndex === 2) return 'wallpaper-blueprint';
    if (settings.wallpaperIndex === 3) return 'wallpaper-chalk';
    return 'whatsapp-doodle-light';
  }, [settings.darkMode, settings.wallpaperIndex]);

  const fontSizeClass =
    settings.fontSize === 'small' ? 'text-[12px]' : settings.fontSize === 'large' ? 'text-[15.5px]' : 'text-[13.5px]';

  const handleSend = () => {
    const trimmed = inputText.trim();
    if (!trimmed) return;
    if (editingMsg) {
      onEditMessage(editingMsg.id, trimmed);
      setEditingMsg(null);
      setInputText('');
      return;
    }

    if (screen === 'private_chat' && activePeer) {
      if (activePeer.blocked) {
        showToast('Unblock user to send messages');
        return;
      }
      onSendMessage({
        roomId: `priv_${activePeer.userId}`,
        content: trimmed,
        type: 'private_message',
        targetUserId: activePeer.userId,
        replyTo: replyingTo,
      });
    } else {
      onSendMessage({
        roomId: activeRoomId,
        content: trimmed,
        type: 'message',
        replyTo: replyingTo,
      });
    }
    setInputText('');
    setReplyingTo(null);
    setShowEmojiTray(false);
  };

  const handleImagePick = (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    if (!file) return;
    const reader = new FileReader();
    reader.onload = () => {
      onSendMessage({
        roomId: screen === 'private_chat' && activePeer ? `priv_${activePeer.userId}` : activeRoomId,
        content: file.name.replace(/\.[^/.]+$/, ''),
        type: screen === 'private_chat' ? 'private_message' : 'image',
        targetUserId: screen === 'private_chat' && activePeer ? activePeer.userId : undefined,
        imageUrl: String(reader.result),
      });
    };
    reader.readAsDataURL(file);
    setShowAttachMenu(false);
    e.target.value = '';
  };

  const handleFilePick = (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    if (!file) return;
    const kb = Math.max(1, Math.round(file.size / 1024));
    onSendMessage({
      roomId: screen === 'private_chat' && activePeer ? `priv_${activePeer.userId}` : activeRoomId,
      content: `Shared file: ${file.name}`,
      type: screen === 'private_chat' ? 'private_message' : 'file',
      targetUserId: screen === 'private_chat' && activePeer ? activePeer.userId : undefined,
      fileName: file.name,
      fileSize: `${kb} KB`,
    });
    setShowAttachMenu(false);
    e.target.value = '';
  };

  const renderTicks = (status: ChatMessage['status']) => {
    if (status === 'sending') return <Clock className="h-3 w-3 text-stone-400" />;
    if (status === 'sent') return <Check className="h-3.5 w-3.5 text-stone-400" />;
    if (status === 'delivered') return <CheckCheck className="h-3.5 w-3.5 text-stone-400" />;
    return (
      <CheckCheck
        className={`h-3.5 w-3.5 ${settings.readReceipts ? 'text-[#34B7F1]' : 'text-stone-400'}`}
      />
    );
  };

  const onlinePeersCount = peers.filter((p) => p.online).length + 1;

  return (
    <div className="relative mx-auto flex h-[740px] w-full max-w-[376px] flex-col overflow-hidden rounded-[36px] border-[8px] border-stone-900 bg-stone-900 shadow-2xl">
      {/* Android Status Bar */}
      <div className="flex h-7 shrink-0 items-center justify-between bg-[#054D44] px-5 text-[11px] font-medium text-emerald-50">
        <span className="tabular-nums">9:25 PM</span>
        <div className="h-3 w-16 rounded-full bg-black/50" />
        <div className="flex items-center gap-1.5">
          <Wifi className="h-3 w-3" />
          <span className="tabular-nums">LAN</span>
        </div>
      </div>

      {/* Screen Container */}
      <div
        className={`relative flex flex-1 flex-col overflow-hidden ${
          settings.darkMode ? 'bg-[#111B21] text-slate-100' : 'bg-white text-stone-900'
        }`}
      >
        {/* Local Push Notification Banner */}
        {notificationBanner && (
          <div
            onClick={() => {
              if (notificationBanner.isPrivate) {
                onOpenPrivateChat(notificationBanner.targetId);
              } else {
                onSelectRoom(notificationBanner.targetId);
                setScreen('chat');
              }
              onDismissNotification();
            }}
            className="absolute left-2 right-2 top-2 z-50 flex cursor-pointer items-center gap-2.5 rounded-2xl border border-emerald-500/30 bg-stone-900/95 p-3 text-white shadow-xl backdrop-blur-md"
          >
            <div className="flex h-9 w-9 shrink-0 items-center justify-center rounded-full bg-[#128C7E] text-lg">
              {notificationBanner.senderEmoji}
            </div>
            <div className="min-w-0 flex-1">
              <div className="flex items-center justify-between">
                <p className="truncate text-xs font-semibold">
                  {notificationBanner.senderName}
                  {notificationBanner.roomName ? ` · ${notificationBanner.roomName}` : ''}
                </p>
                <span className="text-[10px] text-emerald-400">now</span>
              </div>
              <p className="truncate text-xs text-stone-300">
                {settings.notifPreview ? notificationBanner.preview : 'New offline LAN message'}
              </p>
            </div>
            <button
              onClick={(e) => {
                e.stopPropagation();
                onDismissNotification();
              }}
              className="p-1 text-stone-400 hover:text-white"
            >
              <X className="h-3.5 w-3.5" />
            </button>
          </div>
        )}

        {/* Toast Feedback */}
        {toastMsg && (
          <div className="pointer-events-none absolute bottom-20 left-1/2 z-50 -translate-x-1/2 rounded-full bg-stone-900/90 px-4 py-1.5 text-xs font-medium text-white shadow-lg">
            {toastMsg}
          </div>
        )}

        {/* 1. SPLASH SCREEN */}
        {screen === 'splash' && (
          <div className="flex flex-1 flex-col items-center justify-center bg-[#075E54] px-6 text-center text-white">
            <div className="flex h-20 w-20 items-center justify-center rounded-2xl bg-white/15 shadow-lg animate-pulse">
              <Shield className="h-10 w-10 text-emerald-200" />
            </div>
            <h2 className="mt-5 text-2xl font-bold tracking-tight">DEA Labs LAN Chat</h2>
            <p className="mt-1.5 text-xs text-emerald-100/80">
              Offline Wi-Fi &amp; Hotspot Socket Messenger
            </p>
            <button
              onClick={() => setScreen('setup')}
              className="mt-8 text-xs font-medium text-emerald-200 underline underline-offset-4"
            >
              Continue now
            </button>
          </div>
        )}

        {/* 2. PROFILE SETUP SCREEN */}
        {screen === 'setup' && (
          <div className="flex flex-1 flex-col overflow-y-auto p-6">
            <h2 className="text-xl font-bold">Set Up Your LAN Profile</h2>
            <p className="mt-1 text-xs text-stone-500 dark:text-slate-400">
              Visible to nearby Android devices on the same Wi-Fi or Hotspot.
            </p>

            <div className="mt-6 flex flex-col items-center">
              <div
                style={{ backgroundColor: setupColor }}
                className="flex h-20 w-20 items-center justify-center rounded-full text-4xl shadow-md"
              >
                {setupEmoji}
              </div>

              <div className="mt-4 flex flex-wrap justify-center gap-1.5">
                {AVATAR_EMOJIS.map((em) => (
                  <button
                    key={em}
                    onClick={() => setSetupEmoji(em)}
                    className={`flex h-9 w-9 items-center justify-center rounded-lg border text-lg ${
                      setupEmoji === em
                        ? 'border-[#128C7E] bg-emerald-50 dark:bg-emerald-950/40'
                        : 'border-stone-200 dark:border-slate-700'
                    }`}
                  >
                    {em}
                  </button>
                ))}
              </div>

              <div className="mt-3 flex gap-2">
                {AVATAR_COLORS.map((col) => (
                  <button
                    key={col}
                    onClick={() => setSetupColor(col)}
                    style={{ backgroundColor: col }}
                    className={`h-6 w-6 rounded-full ${
                      setupColor === col ? 'ring-2 ring-stone-900 ring-offset-2 dark:ring-white' : ''
                    }`}
                  />
                ))}
              </div>
            </div>

            <div className="mt-6 space-y-3">
              <div>
                <label className="text-xs font-medium text-stone-500">Display Name</label>
                <input
                  type="text"
                  value={setupName}
                  onChange={(e) => setSetupName(e.target.value)}
                  className="mt-1 w-full rounded-xl border border-stone-200 px-3.5 py-2.5 text-sm focus:border-[#128C7E] focus:outline-none dark:border-slate-700 dark:bg-slate-800"
                  placeholder="Enter your name"
                />
              </div>
              <div>
                <label className="text-xs font-medium text-stone-500">About / Status</label>
                <input
                  type="text"
                  value={setupAbout}
                  onChange={(e) => setSetupAbout(e.target.value)}
                  className="mt-1 w-full rounded-xl border border-stone-200 px-3.5 py-2.5 text-sm focus:border-[#128C7E] focus:outline-none dark:border-slate-700 dark:bg-slate-800"
                />
              </div>
            </div>

            <button
              onClick={() => {
                if (!setupName.trim()) return showToast('Enter a Display Name');
                onUpdateLocalUser({
                  ...localUser,
                  displayName: setupName.trim(),
                  about: setupAbout.trim() || "Hey there! I'm using DEA Labs LAN Chat",
                  avatarEmoji: setupEmoji,
                  avatarColor: setupColor,
                });
                setScreen('home');
              }}
              className="mt-auto w-full rounded-xl bg-[#128C7E] py-3 text-sm font-semibold text-white transition-colors hover:bg-[#075E54]"
            >
              Save &amp; Continue
            </button>
          </div>
        )}

        {/* 3. HOME SCREEN */}
        {screen === 'home' && (
          <div className="flex flex-1 flex-col overflow-hidden">
            <div className="flex items-center justify-between bg-[#075E54] px-4 py-3 text-white">
              <div>
                <h2 className="text-base font-bold leading-tight">DEA Labs LAN Chat</h2>
                <p className="text-[11px] text-emerald-100">
                  {localUser.avatarEmoji} {localUser.displayName} · Offline Ready
                </p>
              </div>
              <div className="flex items-center gap-1">
                <button
                  onClick={() => setScreen('profile')}
                  className="flex h-9 w-9 items-center justify-center rounded-full hover:bg-white/10"
                  title="Edit Profile"
                >
                  <UserIcon className="h-4 w-4" />
                </button>
                <button
                  onClick={() => setScreen('settings')}
                  className="flex h-9 w-9 items-center justify-center rounded-full hover:bg-white/10"
                  title="Settings"
                >
                  <Settings className="h-4 w-4" />
                </button>
              </div>
            </div>

            <div className="grid grid-cols-2 gap-3 p-4">
              <button
                onClick={() => setScreen('host')}
                className="flex flex-col items-center justify-center rounded-2xl bg-[#128C7E] p-4 text-white shadow-sm transition-transform active:scale-[0.98]"
              >
                <Radio className="h-6 w-6" />
                <span className="mt-1.5 text-sm font-bold">HOST CHAT</span>
                <span className="mt-0.5 text-[11px] text-emerald-100">Create a Room</span>
              </button>

              <button
                onClick={() => setScreen('join')}
                className="flex flex-col items-center justify-center rounded-2xl bg-[#075E54] p-4 text-white shadow-sm transition-transform active:scale-[0.98]"
              >
                <QrCode className="h-6 w-6" />
                <span className="mt-1.5 text-sm font-bold">JOIN CHAT</span>
                <span className="mt-0.5 text-[11px] text-emerald-100">Scan QR or IP</span>
              </button>
            </div>

            <div className="flex items-center justify-between px-4 pb-2">
              <span className="text-xs font-semibold text-stone-500 dark:text-slate-400">
                Recent Chats &amp; Rooms
              </span>
              <span className="text-[11px] tabular-nums text-stone-400">{rooms.length} chats</span>
            </div>

            <div className="phone-scroll flex-1 divide-y divide-stone-100 overflow-y-auto dark:divide-slate-800">
              {rooms.map((room) => (
                <button
                  key={room.roomId}
                  onClick={() => {
                    if (room.isPrivate && room.peerUserId) {
                      onOpenPrivateChat(room.peerUserId);
                    } else {
                      onSelectRoom(room.roomId);
                      setScreen('chat');
                    }
                  }}
                  className="flex w-full items-center gap-3 px-4 py-3 text-left transition-colors hover:bg-stone-50 dark:hover:bg-slate-800/60"
                >
                  <div className="flex h-11 w-11 shrink-0 items-center justify-center rounded-full bg-emerald-100 text-lg dark:bg-emerald-950/60">
                    {room.isPrivate ? '🔒' : '📡'}
                  </div>
                  <div className="min-w-0 flex-1">
                    <div className="flex items-center justify-between">
                      <p className="truncate text-sm font-semibold">{room.roomName}</p>
                      <span className="text-[11px] tabular-nums text-stone-400">
                        {formatMsgTime(room.lastMessageTime)}
                      </span>
                    </div>
                    <div className="mt-0.5 flex items-center justify-between">
                      <p className="truncate text-xs text-stone-500 dark:text-slate-400">
                        {room.lastMessage}
                      </p>
                      {room.unreadCount > 0 && (
                        <span className="ml-2 flex h-5 min-w-[20px] items-center justify-center rounded-full bg-[#25D366] px-1.5 text-[10px] font-bold text-white tabular-nums">
                          {room.unreadCount}
                        </span>
                      )}
                    </div>
                  </div>
                </button>
              ))}
            </div>
          </div>
        )}

        {/* 4. HOST SCREEN */}
        {screen === 'host' && (
          <div className="flex flex-1 flex-col overflow-hidden">
            <div className="flex items-center gap-2 bg-[#075E54] px-3 py-3 text-white">
              <button onClick={() => setScreen('home')} className="p-1.5">
                <ArrowLeft className="h-5 w-5" />
              </button>
              <h2 className="text-base font-bold">Host LAN Chat Room</h2>
            </div>

            <div className="phone-scroll flex-1 space-y-3.5 overflow-y-auto p-4">
              <div>
                <label className="text-xs font-medium text-stone-500">Room Name</label>
                <input
                  type="text"
                  value={draftHostName}
                  onChange={(e) => setDraftHostName(e.target.value)}
                  className="mt-1 w-full rounded-xl border border-stone-200 px-3 py-2 text-sm dark:border-slate-700 dark:bg-slate-800"
                />
              </div>

              <div>
                <label className="text-xs font-medium text-stone-500">Room Password (Optional)</label>
                <input
                  type="password"
                  value={draftHostPass}
                  onChange={(e) => setDraftHostPass(e.target.value)}
                  placeholder="Leave blank for open LAN room"
                  className="mt-1 w-full rounded-xl border border-stone-200 px-3 py-2 text-sm dark:border-slate-700 dark:bg-slate-800"
                />
              </div>

              <div className="rounded-xl border border-stone-200 bg-stone-50 p-3 text-xs dark:border-slate-800 dark:bg-slate-800/60">
                <div className="flex justify-between">
                  <span className="text-stone-500">Host IP</span>
                  <span className="font-mono font-semibold tabular-nums">{hostIp}</span>
                </div>
                <div className="mt-1 flex justify-between">
                  <span className="text-stone-500">Socket Port</span>
                  <span className="font-mono font-semibold tabular-nums">{hostPort}</span>
                </div>
                <div className="mt-1 flex justify-between">
                  <span className="text-stone-500">Room Code</span>
                  <span className="font-mono font-semibold text-[#128C7E]">{roomCode}</span>
                </div>
              </div>

              {qrDataUrl && (
                <div className="flex flex-col items-center rounded-xl border border-stone-200 bg-white p-3 dark:border-slate-800">
                  <img src={qrDataUrl} alt="Host QR Code" className="h-36 w-36" />
                  <span className="mt-1 text-[11px] text-stone-500">
                    Joiners scan QR to connect instantly
                  </span>
                </div>
              )}

              <button
                onClick={() => {
                  onStartHosting(draftHostName || 'Field Team Alpha', draftHostPass);
                  setScreen('chat');
                }}
                className="w-full rounded-xl bg-[#128C7E] py-3 text-sm font-semibold text-white hover:bg-[#075E54]"
              >
                {isHosting ? 'Open Hosted Room' : 'Start Hosting'}
              </button>

              <div className="grid grid-cols-2 gap-2">
                <button
                  onClick={() => {
                    navigator.clipboard?.writeText(
                      `DEA Labs LAN Chat\nRoom: ${draftHostName}\nIP: ${hostIp}:${hostPort}\nCode: ${roomCode}`
                    );
                    showToast('Room details copied');
                  }}
                  className="flex items-center justify-center gap-1.5 rounded-xl border border-stone-200 py-2 text-xs font-medium dark:border-slate-700"
                >
                  <Share2 className="h-3.5 w-3.5" />
                  Share Details
                </button>
                <button
                  onClick={() => setShowHotspotHelper(true)}
                  className="flex items-center justify-center gap-1.5 rounded-xl border border-stone-200 py-2 text-xs font-medium dark:border-slate-700"
                >
                  <HelpCircle className="h-3.5 w-3.5" />
                  Hotspot Helper
                </button>
              </div>

              <div>
                <p className="text-xs font-semibold text-stone-500">
                  Connected Users ({onlinePeersCount})
                </p>
                <div className="mt-2 space-y-1.5">
                  <div className="flex items-center gap-2 text-xs">
                    <span>{localUser.avatarEmoji}</span>
                    <span className="font-medium">{localUser.displayName} (Host)</span>
                    <span className="ml-auto font-mono text-[11px] text-stone-400">{hostIp}</span>
                  </div>
                  {peers
                    .filter((p) => p.online)
                    .map((p) => (
                      <div key={p.userId} className="flex items-center gap-2 text-xs">
                        <span>{p.avatarEmoji}</span>
                        <span className="font-medium">{p.displayName}</span>
                        <span className="ml-auto font-mono text-[11px] text-stone-400">
                          {p.ipAddress}
                        </span>
                      </div>
                    ))}
                </div>
              </div>
            </div>

            {showHotspotHelper && (
              <div className="absolute inset-0 z-40 flex items-center justify-center bg-black/50 p-5">
                <div className="w-full rounded-2xl bg-white p-5 text-stone-900 shadow-xl dark:bg-slate-900 dark:text-slate-100">
                  <h3 className="text-base font-bold">Hotspot &amp; Wi-Fi Helper</h3>
                  <ol className="mt-3 space-y-2 text-xs text-stone-600 dark:text-slate-300">
                    <li>1. Turn on Mobile Hotspot on the Host phone (no mobile data needed).</li>
                    <li>2. Connect Joiner phones to the Host&apos;s Hotspot or shared Wi-Fi router.</li>
                    <li>3. Press Start Hosting, then scan the QR code on Joiner phones.</li>
                  </ol>
                  <button
                    onClick={() => setShowHotspotHelper(false)}
                    className="mt-4 w-full rounded-xl bg-[#128C7E] py-2.5 text-xs font-semibold text-white"
                  >
                    Got it
                  </button>
                </div>
              </div>
            )}
          </div>
        )}

        {/* 5. JOIN SCREEN */}
        {screen === 'join' && (
          <div className="flex flex-1 flex-col overflow-hidden">
            <div className="flex items-center gap-2 bg-[#075E54] px-3 py-3 text-white">
              <button onClick={() => setScreen('home')} className="p-1.5">
                <ArrowLeft className="h-5 w-5" />
              </button>
              <h2 className="text-base font-bold">Join LAN Chat Room</h2>
            </div>

            <div className="phone-scroll flex-1 space-y-3 overflow-y-auto p-4">
              <div className="grid grid-cols-2 gap-2">
                <button
                  onClick={() => {
                    setScanningLan(true);
                    setTimeout(() => {
                      setScanningLan(false);
                      setDiscoveredHosts([
                        {
                          ip: hostIp,
                          port: 5000,
                          roomName: hostRoomName || 'Field Team Alpha',
                          code: roomCode,
                          protected: Boolean(hostPassword),
                        },
                      ]);
                    }, 700);
                  }}
                  className="flex items-center justify-center gap-1.5 rounded-xl border border-[#128C7E] py-2.5 text-xs font-semibold text-[#128C7E]"
                >
                  <Wifi className="h-3.5 w-3.5" />
                  {scanningLan ? 'Scanning...' : 'Auto-Scan LAN'}
                </button>
                <button
                  onClick={() => {
                    setJoinIp(hostIp);
                    setJoinPort('5000');
                    setJoinRoomName(hostRoomName || 'Field Team Alpha');
                    showToast('QR payload scanned!');
                  }}
                  className="flex items-center justify-center gap-1.5 rounded-xl border border-stone-300 py-2.5 text-xs font-semibold dark:border-slate-700"
                >
                  <QrCode className="h-3.5 w-3.5" />
                  Scan QR Code
                </button>
              </div>

              {discoveredHosts.length > 0 && (
                <div className="rounded-xl border border-emerald-200 bg-emerald-50/70 p-2.5 dark:border-emerald-900 dark:bg-emerald-950/40">
                  <p className="text-[11px] font-semibold text-[#075E54] dark:text-emerald-300">
                    Discovered Hosts on LAN
                  </p>
                  {discoveredHosts.map((h) => (
                    <button
                      key={h.ip}
                      onClick={() => {
                        setJoinIp(h.ip);
                        setJoinPort(String(h.port));
                        setJoinRoomName(h.roomName);
                      }}
                      className="mt-1.5 flex w-full items-center justify-between rounded-lg bg-white px-2.5 py-2 text-left text-xs dark:bg-slate-800"
                    >
                      <span className="font-semibold">{h.roomName}</span>
                      <span className="font-mono text-[11px] text-stone-500">
                        {h.ip}:{h.port}
                      </span>
                    </button>
                  ))}
                </div>
              )}

              <div>
                <label className="text-xs font-medium text-stone-500">Host IP</label>
                <input
                  type="text"
                  value={joinIp}
                  onChange={(e) => setJoinIp(e.target.value)}
                  className="mt-1 w-full rounded-xl border border-stone-200 px-3 py-2 font-mono text-sm dark:border-slate-700 dark:bg-slate-800"
                />
              </div>

              <div className="grid grid-cols-2 gap-2">
                <div>
                  <label className="text-xs font-medium text-stone-500">Port</label>
                  <input
                    type="text"
                    value={joinPort}
                    onChange={(e) => setJoinPort(e.target.value)}
                    className="mt-1 w-full rounded-xl border border-stone-200 px-3 py-2 font-mono text-sm dark:border-slate-700 dark:bg-slate-800"
                  />
                </div>
                <div>
                  <label className="text-xs font-medium text-stone-500">Room Name</label>
                  <input
                    type="text"
                    value={joinRoomName}
                    onChange={(e) => setJoinRoomName(e.target.value)}
                    className="mt-1 w-full rounded-xl border border-stone-200 px-3 py-2 text-sm dark:border-slate-700 dark:bg-slate-800"
                  />
                </div>
              </div>

              <div>
                <label className="text-xs font-medium text-stone-500">Password (if required)</label>
                <input
                  type="password"
                  value={joinPass}
                  onChange={(e) => setJoinPass(e.target.value)}
                  className="mt-1 w-full rounded-xl border border-stone-200 px-3 py-2 text-sm dark:border-slate-700 dark:bg-slate-800"
                />
              </div>

              <button
                onClick={() => {
                  onJoinRoom(joinIp, Number(joinPort) || 5000, joinRoomName || 'LAN Room', joinPass);
                  setScreen('chat');
                }}
                className="w-full rounded-xl bg-[#128C7E] py-3 text-sm font-semibold text-white hover:bg-[#075E54]"
              >
                Join Chat
              </button>
            </div>
          </div>
        )}

        {/* 6 & 7. GROUP CHAT & PRIVATE CHAT SCREEN */}
        {(screen === 'chat' || screen === 'private_chat') && (
          <div className="flex flex-1 flex-col overflow-hidden">
            {/* Chat Top Bar */}
            <div className="flex items-center gap-2 bg-[#075E54] px-2.5 py-2.5 text-white">
              <button onClick={() => setScreen('home')} className="p-1">
                <ArrowLeft className="h-5 w-5" />
              </button>

              {screen === 'private_chat' && activePeer ? (
                <div className="flex min-w-0 flex-1 items-center gap-2">
                  <div
                    style={{ backgroundColor: activePeer.avatarColor }}
                    className="flex h-8 w-8 shrink-0 items-center justify-center rounded-full text-base"
                  >
                    {activePeer.avatarEmoji}
                  </div>
                  <div className="min-w-0 flex-1">
                    <p className="truncate text-sm font-bold leading-tight">{activePeer.displayName}</p>
                    <p className="truncate text-[11px] text-emerald-200">
                      {activePeer.typing
                        ? 'Typing...'
                        : activePeer.online
                        ? 'Online'
                        : `Last seen ${formatMsgTime(activePeer.lastSeen)}`}
                    </p>
                  </div>
                  <button
                    onClick={() => onToggleBlockPeer(activePeer.userId)}
                    className="rounded-lg bg-white/15 px-2.5 py-1 text-[11px] font-medium"
                  >
                    {activePeer.blocked ? 'Unblock' : 'Block'}
                  </button>
                </div>
              ) : (
                <>
                  <div className="min-w-0 flex-1">
                    <p className="truncate text-sm font-bold leading-tight">
                      {currentRoom?.roomName || hostRoomName}
                    </p>
                    <div className="flex items-center gap-1.5 text-[11px] text-emerald-200">
                      <span
                        className={`h-1.5 w-1.5 rounded-full ${
                          isConnected ? 'bg-[#25D366]' : 'bg-amber-400'
                        }`}
                      />
                      <span className="truncate">
                        {typingPeers.length > 0
                          ? `${typingPeers[0].displayName} is typing...`
                          : `${onlinePeersCount} online · ${connectionLabel}`}
                      </span>
                    </div>
                  </div>

                  <button
                    onClick={() => setShowMembersSheet(true)}
                    className="p-1.5 hover:bg-white/10 rounded-full"
                    title="Online Members"
                  >
                    <Users className="h-4 w-4" />
                  </button>
                  <button
                    onClick={() => {
                      setSearchOpen((v) => !v);
                      setSearchTerm('');
                    }}
                    className="p-1.5 hover:bg-white/10 rounded-full"
                    title="Search Messages"
                  >
                    <Search className="h-4 w-4" />
                  </button>
                  <button
                    onClick={() => setScreen('settings')}
                    className="p-1.5 hover:bg-white/10 rounded-full"
                    title="Settings"
                  >
                    <Settings className="h-4 w-4" />
                  </button>
                </>
              )}
            </div>

            {/* Search Input */}
            {searchOpen && (
              <div className="flex items-center gap-2 border-b border-stone-200 bg-white px-3 py-2 dark:border-slate-800 dark:bg-slate-900">
                <Search className="h-4 w-4 text-stone-400" />
                <input
                  type="text"
                  value={searchTerm}
                  onChange={(e) => setSearchTerm(e.target.value)}
                  placeholder="Search messages..."
                  className="flex-1 bg-transparent text-xs focus:outline-none"
                  autoFocus
                />
                <button onClick={() => setSearchOpen(false)}>
                  <X className="h-4 w-4 text-stone-400" />
                </button>
              </div>
            )}

            {/* Pinned Message Banner */}
            {pinnedMessage && (
              <div className="flex items-center justify-between border-b border-emerald-200/70 bg-emerald-50/90 px-3 py-1.5 text-xs text-[#075E54] dark:border-emerald-900 dark:bg-[#1F2C34] dark:text-emerald-300">
                <div className="flex min-w-0 items-center gap-1.5">
                  <Pin className="h-3.5 w-3.5 shrink-0" />
                  <span className="truncate font-medium">
                    {pinnedMessage.senderName}: {pinnedMessage.content}
                  </span>
                </div>
                <button
                  onClick={() => onTogglePin(pinnedMessage.id)}
                  className="ml-2 text-[10px] font-semibold underline"
                >
                  Unpin
                </button>
              </div>
            )}

            {/* Message Thread */}
            <div className={`phone-scroll flex-1 space-y-2 overflow-y-auto px-3 py-2.5 ${wallpaperClass}`}>
              {visibleMessages.map((msg, idx) => {
                const prev = visibleMessages[idx - 1];
                const showDate = !prev || getDateLabel(prev.timestamp) !== getDateLabel(msg.timestamp);
                const isMine = msg.senderId === localUser.userId;

                // Group reactions
                const grouped = msg.reactions.reduce<Record<string, ReactionItem[]>>((acc, r) => {
                  acc[r.emoji] = acc[r.emoji] || [];
                  acc[r.emoji].push(r);
                  return acc;
                }, {});

                return (
                  <React.Fragment key={msg.id}>
                    {showDate && (
                      <div className="my-2 flex justify-center">
                        <span className="rounded-full bg-white/85 px-3 py-0.5 text-[11px] font-medium text-stone-600 shadow-xs dark:bg-[#182229] dark:text-slate-300">
                          {getDateLabel(msg.timestamp)}
                        </span>
                      </div>
                    )}

                    {msg.type === 'system' ? (
                      <div className="my-1 flex justify-center">
                        <span className="rounded-full bg-stone-200/90 px-3 py-0.5 text-[11px] text-stone-700 dark:bg-[#182229] dark:text-slate-300">
                          {msg.content}
                        </span>
                      </div>
                    ) : (
                      <div className={`flex flex-col ${isMine ? 'items-end' : 'items-start'}`}>
                        <div
                          onContextMenu={(e) => {
                            e.preventDefault();
                            setActionMsg(msg);
                          }}
                          style={
                            isMine && !settings.darkMode
                              ? { backgroundColor: settings.bubbleColor || '#DCF8C6' }
                              : undefined
                          }
                          className={`group relative max-w-[82%] cursor-pointer rounded-2xl px-3 py-2 shadow-xs ${
                            isMine
                              ? 'rounded-tr-xs dark:bg-[#005C4B] text-stone-900 dark:text-slate-100'
                              : 'rounded-tl-xs bg-white text-stone-900 dark:bg-[#202C33] dark:text-slate-100'
                          }`}
                        >
                          {/* Quick Action Hover / Tap */}
                          <div className="mb-0.5 flex items-center justify-between gap-3">
                            {!isMine && (
                              <span
                                style={{ color: msg.senderColor }}
                                className="text-[11px] font-bold"
                              >
                                {msg.senderEmoji} {msg.senderName}
                              </span>
                            )}
                            <button
                              onClick={() => setActionMsg(msg)}
                              className="ml-auto text-[10px] text-stone-400 opacity-70 hover:opacity-100"
                              title="Message Actions & Reactions"
                            >
                              •••
                            </button>
                          </div>

                          {/* Quoted Reply */}
                          {msg.replyToId && (
                            <div className="mb-1.5 rounded-lg border-l-2 border-[#128C7E] bg-black/5 px-2 py-1 text-[11px] dark:bg-black/25">
                              <p className="font-semibold text-[#128C7E]">{msg.replyToSender}</p>
                              <p className="truncate opacity-80">{msg.replyToContent}</p>
                            </div>
                          )}

                          {/* Deleted State */}
                          {msg.deletedForEveryone ? (
                            <p className="text-xs italic text-stone-500 dark:text-slate-400">
                              🚫 This message was deleted
                            </p>
                          ) : (
                            <>
                              {msg.imageUrl && (
                                <img
                                  src={msg.imageUrl}
                                  alt={msg.content || 'LAN image'}
                                  onClick={() => setFullscreenImage(msg.imageUrl || null)}
                                  className="mb-1.5 max-h-44 w-full rounded-lg object-cover"
                                />
                              )}

                              {msg.type === 'voice' && (
                                <div className="flex items-center gap-2 py-1">
                                  <button
                                    onClick={() =>
                                      setPlayingVoiceId(playingVoiceId === msg.id ? null : msg.id)
                                    }
                                    className="flex h-8 w-8 items-center justify-center rounded-full bg-[#128C7E] text-white"
                                  >
                                    {playingVoiceId === msg.id ? (
                                      <Pause className="h-3.5 w-3.5" />
                                    ) : (
                                      <Play className="h-3.5 w-3.5" />
                                    )}
                                  </button>
                                  <div className="flex items-center gap-0.5">
                                    {[5, 11, 8, 14, 7, 13, 9, 12, 6, 10, 7].map((h, i) => (
                                      <span
                                        key={i}
                                        style={{ height: `${h}px` }}
                                        className={`w-1 rounded-full ${
                                          playingVoiceId === msg.id ? 'bg-[#128C7E]' : 'bg-stone-400/70'
                                        }`}
                                      />
                                    ))}
                                  </div>
                                  <span className="font-mono text-[11px] tabular-nums text-stone-500">
                                    0:{String(msg.voiceDurationSec || 6).padStart(2, '0')}
                                  </span>
                                </div>
                              )}

                              {msg.type === 'file' && (
                                <div className="mb-1 flex items-center gap-2 rounded-lg bg-black/5 p-2 text-xs dark:bg-black/25">
                                  <FileText className="h-4 w-4 text-[#128C7E]" />
                                  <div className="min-w-0 flex-1">
                                    <p className="truncate font-semibold">{msg.fileName}</p>
                                    <p className="text-[10px] text-stone-500">{msg.fileSize}</p>
                                  </div>
                                  <Download className="h-3.5 w-3.5 text-stone-500" />
                                </div>
                              )}

                              {msg.type !== 'voice' && msg.content && (
                                <p className={`${fontSizeClass} leading-snug break-words`}>
                                  {msg.content}
                                </p>
                              )}
                            </>
                          )}

                          {/* Timestamp + Edited + Ticks */}
                          <div className="mt-1 flex items-center justify-end gap-1 text-[10px] text-stone-500 dark:text-slate-400">
                            {msg.edited && !msg.deletedForEveryone && <span>Edited</span>}
                            {settings.showTime && (
                              <span className="tabular-nums">{formatMsgTime(msg.timestamp)}</span>
                            )}
                            {isMine && renderTicks(msg.status)}
                          </div>
                        </div>

                        {/* Floating Reactions under Bubble */}
                        {Object.keys(grouped).length > 0 && (
                          <div className="-mt-1.5 z-10 flex flex-wrap gap-1 px-1">
                            {Object.entries(grouped).map(([emoji, items]) => (
                              <button
                                key={emoji}
                                onClick={() => setReactorsPopup({ emoji, items })}
                                className="flex items-center gap-0.5 rounded-full border border-stone-200 bg-white px-1.5 py-0.5 text-[11px] shadow-xs dark:border-slate-700 dark:bg-slate-800"
                              >
                                <span>{emoji}</span>
                                <span className="tabular-nums text-[10px] font-semibold">
                                  {items.length}
                                </span>
                              </button>
                            ))}
                          </div>
                        )}
                      </div>
                    )}
                  </React.Fragment>
                );
              })}
              <div ref={chatEndRef} />
            </div>

            {/* Reply / Edit Bar */}
            {(replyingTo || editingMsg) && (
              <div className="flex items-center justify-between border-t border-stone-200 bg-stone-100 px-3 py-2 text-xs dark:border-slate-800 dark:bg-slate-800">
                <div className="min-w-0 border-l-2 border-[#128C7E] pl-2">
                  <p className="font-semibold text-[#128C7E]">
                    {editingMsg ? 'Editing message' : `Replying to ${replyingTo?.senderName}`}
                  </p>
                  <p className="truncate text-stone-500 dark:text-slate-300">
                    {editingMsg ? editingMsg.content : replyingTo?.content}
                  </p>
                </div>
                <button
                  onClick={() => {
                    setReplyingTo(null);
                    setEditingMsg(null);
                    setInputText('');
                  }}
                >
                  <X className="h-4 w-4 text-stone-500" />
                </button>
              </div>
            )}

            {/* Emoji / Stickers Tray */}
            {showEmojiTray && (
              <div className="border-t border-stone-200 bg-white p-2.5 dark:border-slate-800 dark:bg-slate-900">
                <div className="mb-2 flex gap-2">
                  <button
                    onClick={() => setEmojiTab('emoji')}
                    className={`rounded-md px-2.5 py-1 text-xs font-medium ${
                      emojiTab === 'emoji' ? 'bg-[#128C7E] text-white' : 'text-stone-500'
                    }`}
                  >
                    Emojis
                  </button>
                  <button
                    onClick={() => setEmojiTab('stickers')}
                    className={`rounded-md px-2.5 py-1 text-xs font-medium ${
                      emojiTab === 'stickers' ? 'bg-[#128C7E] text-white' : 'text-stone-500'
                    }`}
                  >
                    Stickers
                  </button>
                </div>
                {emojiTab === 'emoji' ? (
                  <div className="flex flex-wrap gap-2">
                    {['😀', '😂', '❤️', '🔥', '👍', '🎉', '📡', '🛡️', '😎', '🙏'].map((em) => (
                      <button
                        key={em}
                        onClick={() => setInputText((t) => t + em)}
                        className="text-xl hover:scale-110"
                      >
                        {em}
                      </button>
                    ))}
                  </div>
                ) : (
                  <div className="grid grid-cols-3 gap-1.5">
                    {STICKERS.map((st) => (
                      <button
                        key={st}
                        onClick={() => {
                          onSendMessage({
                            roomId:
                              screen === 'private_chat' && activePeer
                                ? `priv_${activePeer.userId}`
                                : activeRoomId,
                            content: st,
                            type: screen === 'private_chat' ? 'private_message' : 'sticker',
                            targetUserId:
                              screen === 'private_chat' && activePeer
                                ? activePeer.userId
                                : undefined,
                          });
                          setShowEmojiTray(false);
                        }}
                        className="rounded-lg border border-stone-200 py-1.5 text-xs font-medium hover:bg-stone-50 dark:border-slate-700"
                      >
                        {st}
                      </button>
                    ))}
                  </div>
                )}
              </div>
            )}

            {/* Attach Menu */}
            {showAttachMenu && (
              <div className="flex gap-3 border-t border-stone-200 bg-white px-4 py-2.5 dark:border-slate-800 dark:bg-slate-900">
                <button
                  onClick={() => imageInputRef.current?.click()}
                  className="flex items-center gap-1.5 rounded-lg bg-emerald-50 px-3 py-1.5 text-xs font-medium text-[#075E54] dark:bg-emerald-950/50 dark:text-emerald-300"
                >
                  <ImageIcon className="h-4 w-4" />
                  Image
                </button>
                <button
                  onClick={() => fileInputRef.current?.click()}
                  className="flex items-center gap-1.5 rounded-lg bg-stone-100 px-3 py-1.5 text-xs font-medium text-stone-700 dark:bg-slate-800 dark:text-slate-200"
                >
                  <FileText className="h-4 w-4" />
                  Document / File
                </button>
                <input
                  ref={imageInputRef}
                  type="file"
                  accept="image/*"
                  className="hidden"
                  onChange={handleImagePick}
                />
                <input
                  ref={fileInputRef}
                  type="file"
                  className="hidden"
                  onChange={handleFilePick}
                />
              </div>
            )}

            {/* Bottom Input Bar */}
            <div className="flex items-center gap-2 bg-transparent p-2">
              {isRecordingVoice ? (
                <div className="flex flex-1 items-center justify-between rounded-full border border-red-300 bg-red-50 px-4 py-2 text-xs text-red-700 dark:border-red-900 dark:bg-red-950/60 dark:text-red-300">
                  <span className="font-mono font-semibold tabular-nums">
                    ● Recording 0:{String(recordSeconds).padStart(2, '0')}
                  </span>
                  <div className="flex items-center gap-3">
                    <button
                      onClick={() => {
                        setIsRecordingVoice(false);
                        setRecordSeconds(0);
                      }}
                      className="font-semibold text-stone-500"
                    >
                      Cancel
                    </button>
                    <button
                      onClick={() => {
                        const dur = Math.max(2, recordSeconds);
                        setIsRecordingVoice(false);
                        setRecordSeconds(0);
                        onSendMessage({
                          roomId:
                            screen === 'private_chat' && activePeer
                              ? `priv_${activePeer.userId}`
                              : activeRoomId,
                          content: 'Voice note',
                          type: screen === 'private_chat' ? 'private_message' : 'voice',
                          targetUserId:
                            screen === 'private_chat' && activePeer ? activePeer.userId : undefined,
                          voiceDurationSec: dur,
                        });
                      }}
                      className="rounded-full bg-[#128C7E] px-3 py-1 font-semibold text-white"
                    >
                      Send
                    </button>
                  </div>
                </div>
              ) : (
                <>
                  <div className="flex flex-1 items-center rounded-full border border-stone-200 bg-white px-2.5 py-1.5 shadow-xs dark:border-slate-700 dark:bg-[#202C33]">
                    <button
                      onClick={() => setShowEmojiTray((v) => !v)}
                      className="p-1 text-stone-500 hover:text-[#128C7E]"
                      title="Emoji & Stickers"
                    >
                      <Smile className="h-5 w-5" />
                    </button>
                    <input
                      type="text"
                      value={inputText}
                      onChange={(e) => setInputText(e.target.value)}
                      onKeyDown={(e) => {
                        if (e.key === 'Enter' && (settings.enterToSend || !e.shiftKey)) {
                          e.preventDefault();
                          handleSend();
                        }
                      }}
                      placeholder="Message"
                      className="mx-1.5 flex-1 bg-transparent text-sm focus:outline-none"
                    />
                    <button
                      onClick={() => setShowAttachMenu((v) => !v)}
                      className="p-1 text-stone-500 hover:text-[#128C7E]"
                      title="Attach Image or File"
                    >
                      <Paperclip className="h-4 w-4" />
                    </button>
                    <button
                      onClick={() => {
                        setRecordSeconds(1);
                        setIsRecordingVoice(true);
                      }}
                      className="p-1 text-stone-500 hover:text-[#128C7E]"
                      title="Record Voice Note"
                    >
                      <Mic className="h-4 w-4" />
                    </button>
                  </div>
                  <button
                    onClick={handleSend}
                    className="flex h-10 w-10 shrink-0 items-center justify-center rounded-full bg-[#128C7E] text-white shadow-sm hover:bg-[#075E54]"
                    title="Send Message"
                  >
                    <Send className="h-4 w-4" />
                  </button>
                </>
              )}
            </div>

            {/* Long-press / Message Actions Bottom Sheet */}
            {actionMsg && (
              <div
                onClick={() => setActionMsg(null)}
                className="absolute inset-0 z-40 flex items-end bg-black/45"
              >
                <div
                  onClick={(e) => e.stopPropagation()}
                  className="w-full rounded-t-3xl bg-white p-4 text-stone-900 shadow-xl dark:bg-slate-900 dark:text-slate-100"
                >
                  <div className="mb-3 flex justify-between border-b border-stone-100 pb-3 dark:border-slate-800">
                    {QUICK_REACTIONS.map((em) => (
                      <button
                        key={em}
                        onClick={() => {
                          onToggleReaction(actionMsg.id, em);
                          setActionMsg(null);
                        }}
                        className="text-2xl transition-transform hover:scale-125"
                      >
                        {em}
                      </button>
                    ))}
                  </div>

                  <div className="space-y-1 text-sm">
                    <button
                      onClick={() => {
                        setReplyingTo(actionMsg);
                        setActionMsg(null);
                      }}
                      className="flex w-full items-center gap-3 rounded-lg px-3 py-2 hover:bg-stone-100 dark:hover:bg-slate-800"
                    >
                      <Forward className="h-4 w-4 rotate-180" /> Reply
                    </button>

                    {actionMsg.senderId === localUser.userId && !actionMsg.deletedForEveryone && (
                      <button
                        onClick={() => {
                          setEditingMsg(actionMsg);
                          setInputText(actionMsg.content);
                          setActionMsg(null);
                        }}
                        className="flex w-full items-center gap-3 rounded-lg px-3 py-2 hover:bg-stone-100 dark:hover:bg-slate-800"
                      >
                        <Edit3 className="h-4 w-4" /> Edit Message
                      </button>
                    )}

                    <button
                      onClick={() => {
                        setForwardMsg(actionMsg);
                        setActionMsg(null);
                      }}
                      className="flex w-full items-center gap-3 rounded-lg px-3 py-2 hover:bg-stone-100 dark:hover:bg-slate-800"
                    >
                      <Forward className="h-4 w-4" /> Forward
                    </button>

                    <button
                      onClick={() => {
                        navigator.clipboard?.writeText(actionMsg.content);
                        showToast('Copied to clipboard');
                        setActionMsg(null);
                      }}
                      className="flex w-full items-center gap-3 rounded-lg px-3 py-2 hover:bg-stone-100 dark:hover:bg-slate-800"
                    >
                      <Copy className="h-4 w-4" /> Copy
                    </button>

                    <button
                      onClick={() => {
                        onTogglePin(actionMsg.id);
                        setActionMsg(null);
                      }}
                      className="flex w-full items-center gap-3 rounded-lg px-3 py-2 hover:bg-stone-100 dark:hover:bg-slate-800"
                    >
                      <Pin className="h-4 w-4" /> {actionMsg.pinned ? 'Unpin' : 'Pin Message'}
                    </button>

                    <button
                      onClick={() => {
                        onDeleteMessage(actionMsg.id, false);
                        setActionMsg(null);
                      }}
                      className="flex w-full items-center gap-3 rounded-lg px-3 py-2 text-red-600 hover:bg-red-50 dark:hover:bg-red-950/30"
                    >
                      <Trash2 className="h-4 w-4" /> Delete for Me
                    </button>

                    {actionMsg.senderId === localUser.userId && (
                      <button
                        onClick={() => {
                          onDeleteMessage(actionMsg.id, true);
                          setActionMsg(null);
                        }}
                        className="flex w-full items-center gap-3 rounded-lg px-3 py-2 text-red-600 hover:bg-red-50 dark:hover:bg-red-950/30"
                      >
                        <Trash2 className="h-4 w-4" /> Delete for Everyone
                      </button>
                    )}
                  </div>
                </div>
              </div>
            )}

            {/* Who Reacted Sheet */}
            {reactorsPopup && (
              <div
                onClick={() => setReactorsPopup(null)}
                className="absolute inset-0 z-40 flex items-end bg-black/45"
              >
                <div
                  onClick={(e) => e.stopPropagation()}
                  className="w-full rounded-t-3xl bg-white p-4 dark:bg-slate-900"
                >
                  <div className="mb-3 flex items-center justify-between">
                    <h3 className="text-sm font-bold">
                      {reactorsPopup.emoji} Reactions ({reactorsPopup.items.length})
                    </h3>
                    <button onClick={() => setReactorsPopup(null)}>
                      <X className="h-4 w-4" />
                    </button>
                  </div>
                  <div className="space-y-2">
                    {reactorsPopup.items.map((r, i) => (
                      <div key={i} className="flex items-center justify-between text-xs">
                        <span>{r.userName}</span>
                        <span>{r.emoji}</span>
                      </div>
                    ))}
                  </div>
                </div>
              </div>
            )}

            {/* Forward Sheet */}
            {forwardMsg && (
              <div
                onClick={() => setForwardMsg(null)}
                className="absolute inset-0 z-40 flex items-end bg-black/45"
              >
                <div
                  onClick={(e) => e.stopPropagation()}
                  className="w-full rounded-t-3xl bg-white p-4 dark:bg-slate-900"
                >
                  <h3 className="mb-3 text-sm font-bold">Forward Message to...</h3>
                  <div className="space-y-1.5">
                    {peers.map((p) => (
                      <button
                        key={p.userId}
                        onClick={() => {
                          onForwardMessage(forwardMsg, p.userId, true);
                          setForwardMsg(null);
                          showToast(`Forwarded to ${p.displayName}`);
                        }}
                        className="flex w-full items-center gap-2.5 rounded-xl p-2 text-left text-xs hover:bg-stone-100 dark:hover:bg-slate-800"
                      >
                        <span className="text-lg">{p.avatarEmoji}</span>
                        <span className="font-semibold">{p.displayName}</span>
                        <span className="ml-auto text-stone-400">Private</span>
                      </button>
                    ))}
                  </div>
                </div>
              </div>
            )}

            {/* Online Members Sheet */}
            {showMembersSheet && (
              <div
                onClick={() => setShowMembersSheet(false)}
                className="absolute inset-0 z-40 flex items-end bg-black/45"
              >
                <div
                  onClick={(e) => e.stopPropagation()}
                  className="w-full rounded-t-3xl bg-white p-4 dark:bg-slate-900"
                >
                  <div className="mb-3 flex items-center justify-between">
                    <div>
                      <h3 className="text-sm font-bold">Online Members ({onlinePeersCount})</h3>
                      <p className="text-[11px] text-stone-500">Tap any member for 1-on-1 Private Chat</p>
                    </div>
                    <button onClick={() => setShowMembersSheet(false)}>
                      <X className="h-4 w-4" />
                    </button>
                  </div>
                  <div className="max-h-72 space-y-2 overflow-y-auto">
                    <div className="flex items-center gap-3 rounded-xl bg-stone-50 p-2.5 dark:bg-slate-800/70">
                      <div
                        style={{ backgroundColor: localUser.avatarColor }}
                        className="flex h-9 w-9 items-center justify-center rounded-full text-lg"
                      >
                        {localUser.avatarEmoji}
                      </div>
                      <div className="flex-1">
                        <p className="text-xs font-bold">{localUser.displayName} (You)</p>
                        <p className="text-[11px] text-stone-500">{localUser.about}</p>
                      </div>
                      <span className="text-[11px] font-medium text-[#128C7E]">Online</span>
                    </div>

                    {peers.map((p) => (
                      <button
                        key={p.userId}
                        onClick={() => {
                          setShowMembersSheet(false);
                          onOpenPrivateChat(p.userId);
                        }}
                        className="flex w-full items-center gap-3 rounded-xl p-2.5 text-left hover:bg-stone-100 dark:hover:bg-slate-800"
                      >
                        <div
                          style={{ backgroundColor: p.avatarColor }}
                          className="flex h-9 w-9 items-center justify-center rounded-full text-lg"
                        >
                          {p.avatarEmoji}
                        </div>
                        <div className="min-w-0 flex-1">
                          <p className="truncate text-xs font-bold">{p.displayName}</p>
                          <p className="truncate text-[11px] text-stone-500">{p.about}</p>
                        </div>
                        <div className="flex items-center gap-1.5 text-[11px]">
                          <span
                            className={`h-2 w-2 rounded-full ${
                              p.online ? 'bg-[#25D366]' : 'bg-stone-400'
                            }`}
                          />
                          <span className={p.online ? 'text-[#128C7E] font-medium' : 'text-stone-400'}>
                            {p.online ? 'Online Now' : formatMsgTime(p.lastSeen)}
                          </span>
                        </div>
                      </button>
                    ))}
                  </div>
                </div>
              </div>
            )}

            {/* Fullscreen Image Viewer */}
            {fullscreenImage && (
              <div
                onClick={() => setFullscreenImage(null)}
                className="absolute inset-0 z-50 flex flex-col items-center justify-center bg-black/95 p-4"
              >
                <button
                  onClick={() => setFullscreenImage(null)}
                  className="self-end p-2 text-white"
                >
                  <X className="h-5 w-5" />
                </button>
                <img
                  src={fullscreenImage}
                  alt="Full preview"
                  className="max-h-[80%] max-w-full rounded-lg object-contain"
                />
              </div>
            )}
          </div>
        )}

        {/* 8. SETTINGS SCREEN */}
        {screen === 'settings' && (
          <div className="flex flex-1 flex-col overflow-hidden">
            <div className="flex items-center gap-2 bg-[#075E54] px-3 py-3 text-white">
              <button onClick={() => setScreen('home')} className="p-1.5">
                <ArrowLeft className="h-5 w-5" />
              </button>
              <h2 className="text-base font-bold">Settings</h2>
            </div>

            <div className="phone-scroll flex-1 space-y-5 overflow-y-auto p-4 text-xs">
              {/* Profile Link */}
              <button
                onClick={() => setScreen('profile')}
                className="flex w-full items-center gap-3 rounded-2xl border border-stone-200 p-3 text-left dark:border-slate-800"
              >
                <div
                  style={{ backgroundColor: localUser.avatarColor }}
                  className="flex h-11 w-11 items-center justify-center rounded-full text-xl"
                >
                  {localUser.avatarEmoji}
                </div>
                <div className="min-w-0 flex-1">
                  <p className="text-sm font-bold">{localUser.displayName}</p>
                  <p className="truncate text-stone-500">{localUser.about}</p>
                </div>
                <span className="font-semibold text-[#128C7E]">Edit</span>
              </button>

              {/* Appearance */}
              <div className="space-y-2.5">
                <p className="font-bold text-stone-500">Appearance</p>
                <label className="flex items-center justify-between">
                  <span>Dark Mode</span>
                  <input
                    type="checkbox"
                    checked={settings.darkMode}
                    onChange={(e) => onUpdateSettings({ ...settings, darkMode: e.target.checked })}
                    className="h-4 w-4 accent-[#128C7E]"
                  />
                </label>

                <div>
                  <span className="block mb-1.5">Chat Wallpaper (5 Themes)</span>
                  <div className="flex flex-wrap gap-1.5">
                    {WALLPAPER_LABELS.map((label, idx) => (
                      <button
                        key={label}
                        onClick={() => onUpdateSettings({ ...settings, wallpaperIndex: idx })}
                        className={`rounded-lg border px-2 py-1 text-[11px] ${
                          settings.wallpaperIndex === idx
                            ? 'border-[#128C7E] bg-emerald-50 font-semibold text-[#075E54] dark:bg-emerald-950/60 dark:text-emerald-300'
                            : 'border-stone-200 dark:border-slate-700'
                        }`}
                      >
                        {label}
                      </button>
                    ))}
                  </div>
                </div>

                <div>
                  <span className="block mb-1.5">My Bubble Color</span>
                  <div className="flex gap-2">
                    {BUBBLE_COLORS.map((c) => (
                      <button
                        key={c}
                        onClick={() => onUpdateSettings({ ...settings, bubbleColor: c })}
                        style={{ backgroundColor: c }}
                        className={`h-6 w-6 rounded-full border border-stone-300 ${
                          settings.bubbleColor === c ? 'ring-2 ring-[#128C7E]' : ''
                        }`}
                      />
                    ))}
                  </div>
                </div>

                <div className="flex items-center justify-between">
                  <span>Font Size</span>
                  <div className="flex gap-1">
                    {(['small', 'medium', 'large'] as const).map((sz) => (
                      <button
                        key={sz}
                        onClick={() => onUpdateSettings({ ...settings, fontSize: sz })}
                        className={`rounded-md px-2 py-1 capitalize ${
                          settings.fontSize === sz
                            ? 'bg-[#128C7E] text-white'
                            : 'bg-stone-100 dark:bg-slate-800'
                        }`}
                      >
                        {sz}
                      </button>
                    ))}
                  </div>
                </div>
              </div>

              {/* Notifications */}
              <div className="space-y-2 border-t border-stone-100 pt-3 dark:border-slate-800">
                <p className="font-bold text-stone-500">Notifications</p>
                {(
                  [
                    ['Enable Notifications', 'notificationsEnabled'],
                    ['Notification Sound', 'notifSound'],
                    ['Vibration', 'notifVibrate'],
                    ['Show Message Preview', 'notifPreview'],
                    ['Private Chat Notifications', 'notifPrivate'],
                    ['Group Chat Notifications', 'notifGroup'],
                  ] as const
                ).map(([label, key]) => (
                  <label key={key} className="flex items-center justify-between">
                    <span>{label}</span>
                    <input
                      type="checkbox"
                      checked={settings[key]}
                      onChange={(e) => onUpdateSettings({ ...settings, [key]: e.target.checked })}
                      className="h-4 w-4 accent-[#128C7E]"
                    />
                  </label>
                ))}
              </div>

              {/* Chat & Privacy */}
              <div className="space-y-2 border-t border-stone-100 pt-3 dark:border-slate-800">
                <p className="font-bold text-stone-500">Chat &amp; Privacy</p>
                {(
                  [
                    ['Enter to Send', 'enterToSend'],
                    ['Show Timestamps', 'showTime'],
                    ['Show Read Receipts (Blue Ticks)', 'readReceipts'],
                    ['Auto-download Images', 'autoDownloadImages'],
                    ['Show Online Status', 'showOnlineStatus'],
                    ['Show Typing Indicator', 'showTypingIndicator'],
                  ] as const
                ).map(([label, key]) => (
                  <label key={key} className="flex items-center justify-between">
                    <span>{label}</span>
                    <input
                      type="checkbox"
                      checked={settings[key]}
                      onChange={(e) => onUpdateSettings({ ...settings, [key]: e.target.checked })}
                      className="h-4 w-4 accent-[#128C7E]"
                    />
                  </label>
                ))}

                {/* Blocked Users List */}
                <div className="pt-2">
                  <p className="font-semibold text-stone-600 dark:text-slate-300">
                    Blocked Users ({peers.filter((p) => p.blocked).length})
                  </p>
                  {peers.filter((p) => p.blocked).length === 0 ? (
                    <p className="mt-1 text-[11px] text-stone-400">No blocked users</p>
                  ) : (
                    peers
                      .filter((p) => p.blocked)
                      .map((b) => (
                        <div key={b.userId} className="mt-1 flex items-center justify-between">
                          <span>
                            {b.avatarEmoji} {b.displayName}
                          </span>
                          <button
                            onClick={() => onToggleBlockPeer(b.userId)}
                            className="font-semibold text-[#128C7E]"
                          >
                            Unblock
                          </button>
                        </div>
                      ))
                  )}
                </div>

                <button
                  onClick={() => {
                    onClearHistory();
                    showToast('Chat history cleared');
                  }}
                  className="mt-2 w-full rounded-xl border border-red-200 py-2 font-semibold text-red-600 dark:border-red-900"
                >
                  Clear All Chat History
                </button>
              </div>

              {/* About */}
              <div className="border-t border-stone-100 pt-3 text-stone-500 dark:border-slate-800">
                <p className="font-semibold text-stone-700 dark:text-slate-300">
                  DEA Labs LAN Chat v1.0.0
                </p>
                <p>Developer: DEA Labs · Offline Java Socket Messenger</p>
              </div>
            </div>
          </div>
        )}

        {/* 9. PROFILE SCREEN */}
        {screen === 'profile' && (
          <div className="flex flex-1 flex-col overflow-hidden">
            <div className="flex items-center gap-2 bg-[#075E54] px-3 py-3 text-white">
              <button onClick={() => setScreen('home')} className="p-1.5">
                <ArrowLeft className="h-5 w-5" />
              </button>
              <h2 className="text-base font-bold">Edit Profile</h2>
            </div>

            <div className="flex-1 space-y-4 p-5">
              <div className="flex flex-col items-center">
                <div
                  style={{ backgroundColor: setupColor }}
                  className="flex h-20 w-20 items-center justify-center rounded-full text-4xl"
                >
                  {setupEmoji}
                </div>
                <div className="mt-3 flex flex-wrap justify-center gap-1.5">
                  {AVATAR_EMOJIS.map((em) => (
                    <button
                      key={em}
                      onClick={() => setSetupEmoji(em)}
                      className="rounded border border-stone-200 px-2 py-1 text-base dark:border-slate-700"
                    >
                      {em}
                    </button>
                  ))}
                </div>
                <div className="mt-2 flex gap-2">
                  {AVATAR_COLORS.map((col) => (
                    <button
                      key={col}
                      onClick={() => setSetupColor(col)}
                      style={{ backgroundColor: col }}
                      className="h-5 w-5 rounded-full"
                    />
                  ))}
                </div>
              </div>

              <div>
                <label className="text-xs font-medium text-stone-500">Username</label>
                <input
                  type="text"
                  value={setupName}
                  onChange={(e) => setSetupName(e.target.value)}
                  className="mt-1 w-full rounded-xl border border-stone-200 px-3 py-2 text-sm dark:border-slate-700 dark:bg-slate-800"
                />
              </div>

              <div>
                <label className="text-xs font-medium text-stone-500">About / Status</label>
                <input
                  type="text"
                  value={setupAbout}
                  onChange={(e) => setSetupAbout(e.target.value)}
                  className="mt-1 w-full rounded-xl border border-stone-200 px-3 py-2 text-sm dark:border-slate-700 dark:bg-slate-800"
                />
              </div>

              <button
                onClick={() => {
                  onUpdateLocalUser({
                    ...localUser,
                    displayName: setupName.trim() || localUser.displayName,
                    about: setupAbout.trim(),
                    avatarEmoji: setupEmoji,
                    avatarColor: setupColor,
                  });
                  showToast('Profile saved');
                  setScreen('home');
                }}
                className="w-full rounded-xl bg-[#128C7E] py-3 text-sm font-semibold text-white"
              >
                Save Profile
              </button>
            </div>
          </div>
        )}
      </div>

      {/* Android Navigation Bar */}
      <div className="flex h-7 shrink-0 items-center justify-center gap-12 bg-stone-950 text-stone-500">
        <span className="h-2.5 w-2.5 rounded-xs border border-stone-500" />
        <span className="h-2.5 w-2.5 rounded-full border border-stone-500" />
        <button
          onClick={() => setScreen('home')}
          className="text-[10px] font-medium text-stone-400 hover:text-white"
        >
          ◀
        </button>
      </div>
    </div>
  );
}
