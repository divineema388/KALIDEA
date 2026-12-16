export type AppScreen =
  | 'splash'
  | 'setup'
  | 'home'
  | 'host'
  | 'join'
  | 'chat'
  | 'private_chat'
  | 'settings'
  | 'profile';

export type MessageStatus = 'sending' | 'sent' | 'delivered' | 'seen';

export type MessageType =
  | 'message'
  | 'image'
  | 'voice'
  | 'file'
  | 'sticker'
  | 'system'
  | 'private_message';

export interface ReactionItem {
  emoji: string;
  userId: string;
  userName: string;
}

export interface ChatMessage {
  id: string;
  roomId: string;
  senderId: string;
  senderName: string;
  senderEmoji: string;
  senderColor: string;
  targetUserId?: string;
  type: MessageType;
  content: string;
  imageUrl?: string;
  fileName?: string;
  fileSize?: string;
  voiceDurationSec?: number;
  timestamp: number;
  replyToId?: string;
  replyToSender?: string;
  replyToContent?: string;
  edited?: boolean;
  deletedForEveryone?: boolean;
  deletedForMe?: boolean;
  pinned?: boolean;
  status: MessageStatus;
  reactions: ReactionItem[];
}

export interface PeerUser {
  userId: string;
  displayName: string;
  avatarEmoji: string;
  avatarColor: string;
  about: string;
  ipAddress: string;
  online: boolean;
  typing: boolean;
  blocked: boolean;
  lastSeen: number;
  unreadPrivateCount: number;
}

export interface ChatRoomSummary {
  roomId: string;
  roomName: string;
  hostIp: string;
  port: number;
  roomCode: string;
  password?: string;
  isPrivate: boolean;
  peerUserId?: string;
  lastMessage: string;
  lastMessageTime: number;
  unreadCount: number;
  isHostedByMe: boolean;
}

export interface AppSettings {
  darkMode: boolean;
  wallpaperIndex: number; // 0..4
  bubbleColor: string;
  fontSize: 'small' | 'medium' | 'large';
  notificationsEnabled: boolean;
  notifSound: boolean;
  notifVibrate: boolean;
  notifPreview: boolean;
  notifPrivate: boolean;
  notifGroup: boolean;
  enterToSend: boolean;
  showTime: boolean;
  readReceipts: boolean;
  autoDownloadImages: boolean;
  showOnlineStatus: boolean;
  showTypingIndicator: boolean;
}

export interface ProtocolLogPacket {
  id: string;
  direction: 'OUT' | 'IN';
  timestamp: string;
  json: string;
}

export interface LocalNotificationBanner {
  id: string;
  senderName: string;
  senderEmoji: string;
  preview: string;
  isPrivate: boolean;
  targetId: string;
  roomName?: string;
}
