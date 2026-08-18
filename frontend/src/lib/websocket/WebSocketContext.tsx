'use client';

import React, { createContext, useContext, useEffect, useState, useCallback, useRef } from 'react';
import { useAuth } from '@/lib/auth/AuthContext';
import {
  UserPresenceDto,
  PresenceEvent,
  StudyInvitationEvent,
  NotificationDto,
  getPartnersPresence,
  sendHeartbeat,
  acceptStudyInvitation,
  declineStudyInvitation,
  getUnreadNotificationCount,
  getWebSocketUrl,
  getAccessToken
} from '@/lib/api/client';

interface WebSocketContextType {
  isConnected: boolean;
  presenceMap: Record<string, UserPresenceDto>;
  incomingInvitation: StudyInvitationEvent | null;
  latestNotification: NotificationDto | null;
  unreadNotifCount: number;
  refreshUnreadCount: () => Promise<void>;
  acceptInvitation: (sessionId: string) => Promise<void>;
  declineInvitation: (sessionId: string) => Promise<void>;
  clearInvitation: () => void;
  getPartnerPresence: (userId: string) => UserPresenceDto | undefined;
}

const WebSocketContext = createContext<WebSocketContextType | undefined>(undefined);

export function WebSocketProvider({ children }: { children: React.ReactNode }) {
  const { user } = useAuth();
  const isAuthenticated = Boolean(user);
  const [isConnected, setIsConnected] = useState<boolean>(false);
  const [presenceMap, setPresenceMap] = useState<Record<string, UserPresenceDto>>({});
  const [incomingInvitation, setIncomingInvitation] = useState<StudyInvitationEvent | null>(null);
  const [latestNotification, setLatestNotification] = useState<NotificationDto | null>(null);
  const [unreadNotifCount, setUnreadNotifCount] = useState<number>(0);

  const socketRef = useRef<WebSocket | null>(null);
  const heartbeatTimerRef = useRef<NodeJS.Timeout | null>(null);
  const reconnectTimerRef = useRef<NodeJS.Timeout | null>(null);

  // 1. Initial REST fetch of partners presence & unread notification count
  const refreshPresenceList = useCallback(async () => {
    if (!isAuthenticated) return;
    try {
      const res = await getPartnersPresence();
      if (res.data) {
        const map: Record<string, UserPresenceDto> = {};
        res.data.forEach((p) => {
          map[p.userId] = p;
        });
        setPresenceMap(map);
      }
    } catch {
      // Ignored if offline
    }
  }, [isAuthenticated]);

  const refreshUnreadCount = useCallback(async () => {
    if (!isAuthenticated) return;
    try {
      const res = await getUnreadNotificationCount();
      if (res.data) {
        setUnreadNotifCount(res.data.unreadCount);
      }
    } catch {
      // Ignored if offline
    }
  }, [isAuthenticated]);

  // 2. Heartbeat loop (every 30s)
  useEffect(() => {
    if (!isAuthenticated) return;
    refreshPresenceList();
    refreshUnreadCount();

    // Initial heartbeat
    sendHeartbeat().catch(() => {});

    heartbeatTimerRef.current = setInterval(() => {
      sendHeartbeat().catch(() => {});
    }, 30000);

    return () => {
      if (heartbeatTimerRef.current) clearInterval(heartbeatTimerRef.current);
    };
  }, [isAuthenticated, refreshPresenceList, refreshUnreadCount]);

  // 3. Connect to WebSocket & STOMP
  const connectWebSocket = useCallback(() => {
    if (!isAuthenticated || !user) return;

    try {
      const wsUrl = getWebSocketUrl();
      const ws = new WebSocket(wsUrl);
      socketRef.current = ws;

      ws.onopen = () => {
        setIsConnected(true);
        // Send STOMP CONNECT frame with Bearer token if available
        const token = getAccessToken();
        const authHeader = token ? `Authorization:Bearer ${token}\n` : '';
        const connectFrame =
          `CONNECT\naccept-version:1.2,1.1,1.0\nheart-beat:10000,10000\n${authHeader}\n\0`;
        ws.send(connectFrame);
      };

      ws.onmessage = (event) => {
        const text = typeof event.data === 'string' ? event.data : '';
        if (text.startsWith('CONNECTED')) {
          // Subscribe to user destinations
          const subPresence = `SUBSCRIBE\nid:sub-presence\ndestination:/user/queue/presence\n\n\0`;
          const subInvitations = `SUBSCRIBE\nid:sub-invitations\ndestination:/user/queue/invitations\n\n\0`;
          const subNotifications = `SUBSCRIBE\nid:sub-notifications\ndestination:/user/queue/notifications\n\n\0`;
          const subTopicPresence = `SUBSCRIBE\nid:sub-topic-presence\ndestination:/topic/presence\n\n\0`;

          ws.send(subPresence);
          ws.send(subInvitations);
          ws.send(subNotifications);
          ws.send(subTopicPresence);

          // Reconcile unread notifications on connect/reconnect
          refreshUnreadCount();
        } else if (text.startsWith('MESSAGE')) {
          // Parse body
          const bodyIndex = text.indexOf('\n\n');
          if (bodyIndex !== -1) {
            const body = text.substring(bodyIndex + 2).replace(/\0$/, '').trim();
            if (body) {
              try {
                const parsed = JSON.parse(body);
                if (parsed.title && parsed.type && parsed.hasOwnProperty('read')) {
                  // It's a NotificationDto
                  setLatestNotification(parsed as NotificationDto);
                  setUnreadNotifCount((prev) => prev + 1);
                } else if (parsed.sharedSessionId && parsed.hostId) {
                  // It's a StudyInvitationEvent
                  setIncomingInvitation(parsed as StudyInvitationEvent);
                } else if (parsed.eventType || parsed.status) {
                  // It's a PresenceEvent
                  const pres = parsed as PresenceEvent;
                  setPresenceMap((prev) => ({
                    ...prev,
                    [pres.userId]: {
                      userId: pres.userId,
                      displayName: pres.displayName,
                      status: pres.status,
                      lastSeen: pres.timestamp || new Date().toISOString(),
                      currentSubjectName: pres.subjectName,
                      currentSubjectColor: pres.subjectColor,
                      sharedSessionId: pres.sharedSessionId,
                    },
                  }));
                }
              } catch {
                // Ignore non-json frames
              }
            }
          }
        }
      };

      ws.onclose = () => {
        setIsConnected(false);
        // Attempt reconnect after 5s
        reconnectTimerRef.current = setTimeout(() => {
          connectWebSocket();
        }, 5000);
      };

      ws.onerror = () => {
        setIsConnected(false);
      };
    } catch {
      setIsConnected(false);
    }
  }, [isAuthenticated, user, refreshUnreadCount]);

  useEffect(() => {
    if (isAuthenticated) {
      connectWebSocket();
    } else {
      if (socketRef.current) socketRef.current.close();
      setIsConnected(false);
    }

    return () => {
      if (reconnectTimerRef.current) clearTimeout(reconnectTimerRef.current);
      if (socketRef.current) socketRef.current.close();
    };
  }, [isAuthenticated, connectWebSocket]);

  const handleAcceptInvitation = async (sessionId: string) => {
    await acceptStudyInvitation(sessionId);
    setIncomingInvitation(null);
    window.location.href = `/focus/shared/${sessionId}`;
  };

  const handleDeclineInvitation = async (sessionId: string) => {
    await declineStudyInvitation(sessionId);
    setIncomingInvitation(null);
  };

  const clearInvitation = () => setIncomingInvitation(null);

  const getPartnerPresence = (userId: string) => {
    return presenceMap[userId];
  };

  return (
    <WebSocketContext.Provider
      value={{
        isConnected,
        presenceMap,
        incomingInvitation,
        latestNotification,
        unreadNotifCount,
        refreshUnreadCount,
        acceptInvitation: handleAcceptInvitation,
        declineInvitation: handleDeclineInvitation,
        clearInvitation,
        getPartnerPresence,
      }}
    >
      {children}
    </WebSocketContext.Provider>
  );
}

export function useWebSocket() {
  const context = useContext(WebSocketContext);
  if (!context) {
    throw new Error('useWebSocket must be used within a WebSocketProvider');
  }
  return context;
}
