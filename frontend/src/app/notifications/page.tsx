'use client';

import React, { useState, useEffect, useCallback } from 'react';
import { useRouter } from 'next/navigation';
import { useAuth } from '@/lib/auth/AuthContext';
import { useWebSocket } from '@/lib/websocket/WebSocketContext';
import {
  NotificationDto,
  getNotifications,
  markNotificationAsRead,
  markAllNotificationsAsRead,
  deleteNotification
} from '@/lib/api/client';
import {
  Bell,
  CheckCheck,
  Trash2,
  Check,
  Sparkles,
  Users,
  Target,
  Calendar,
  Flame,
  ExternalLink,
  ChevronLeft,
  ChevronRight,
  Inbox
} from 'lucide-react';

export default function NotificationsPage() {
  const router = useRouter();
  const { user, isLoading: authLoading } = useAuth();
  const { refreshUnreadCount, latestNotification } = useWebSocket();

  const [activeTab, setActiveTab] = useState<'all' | 'unread'>('all');
  const [notifications, setNotifications] = useState<NotificationDto[]>([]);
  const [totalElements, setTotalElements] = useState<number>(0);
  const [totalPages, setTotalPages] = useState<number>(1);
  const [page, setPage] = useState<number>(0);
  const [loading, setLoading] = useState<boolean>(true);
  const [error, setError] = useState<string | null>(null);

  const fetchNotifs = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const res = await getNotifications(activeTab === 'unread', page, 15);
      if (res.data) {
        setNotifications(res.data.content || []);
        setTotalElements(res.data.totalElements || 0);
        setTotalPages(res.data.totalPages || 1);
      }
    } catch (err: any) {
      setError(err.message || 'Failed to load notifications');
    } finally {
      setLoading(false);
    }
  }, [activeTab, page]);

  useEffect(() => {
    if (!authLoading && !user) {
      router.push('/login');
      return;
    }
    if (user) {
      fetchNotifs();
    }
  }, [user, authLoading, router, fetchNotifs]);

  // Real-time notification arrival
  useEffect(() => {
    if (latestNotification) {
      if (activeTab === 'all' || !latestNotification.read) {
        setNotifications((prev) => [latestNotification, ...prev]);
        setTotalElements((prev) => prev + 1);
      }
    }
  }, [latestNotification, activeTab]);

  const handleMarkRead = async (id: string) => {
    try {
      await markNotificationAsRead(id);
      setNotifications((prev) =>
        prev.map((n) => (n.id === id ? { ...n, read: true } : n))
      );
      refreshUnreadCount();
    } catch (err: any) {
      setError(err.message || 'Failed to mark as read');
    }
  };

  const handleMarkAllRead = async () => {
    try {
      await markAllNotificationsAsRead();
      setNotifications((prev) => prev.map((n) => ({ ...n, read: true })));
      refreshUnreadCount();
      if (activeTab === 'unread') {
        setNotifications([]);
        setTotalElements(0);
      }
    } catch (err: any) {
      setError(err.message || 'Failed to mark all as read');
    }
  };

  const handleDelete = async (id: string) => {
    try {
      await deleteNotification(id);
      setNotifications((prev) => prev.filter((n) => n.id !== id));
      setTotalElements((prev) => Math.max(0, prev - 1));
      refreshUnreadCount();
    } catch (err: any) {
      setError(err.message || 'Failed to delete notification');
    }
  };

  const getNotifIcon = (type: string) => {
    switch (type) {
      case 'PARTNER_REQUEST':
      case 'PARTNER_ACCEPTED':
      case 'PARTNER_REMOVED':
        return <Users className="w-5 h-5 text-indigo-400" />;
      case 'STUDY_INVITATION':
      case 'STUDY_STARTED':
      case 'STUDY_PAUSED':
      case 'STUDY_COMPLETED':
        return <Sparkles className="w-5 h-5 text-sky-400" />;
      case 'GOAL_REMINDER':
      case 'GOAL_COMPLETED':
        return <Target className="w-5 h-5 text-purple-400" />;
      case 'SCHEDULE_REMINDER':
      case 'SCHEDULE_COMPLETED':
      case 'SCHEDULE_SKIPPED':
        return <Calendar className="w-5 h-5 text-emerald-400" />;
      case 'STREAK_MILESTONE':
        return <Flame className="w-5 h-5 text-amber-400" />;
      default:
        return <Bell className="w-5 h-5 text-gray-400" />;
    }
  };

  const formatTimestamp = (dateStr: string) => {
    try {
      const d = new Date(dateStr);
      return d.toLocaleDateString(undefined, {
        month: 'short',
        day: 'numeric',
        hour: '2-digit',
        minute: '2-digit',
      });
    } catch {
      return dateStr;
    }
  };

  const handleActionClick = (n: NotificationDto) => {
    if (!n.read) {
      handleMarkRead(n.id);
    }
    if (n.type === 'PARTNER_REQUEST' || n.type === 'PARTNER_ACCEPTED') {
      router.push('/partner');
    } else if (n.type === 'STUDY_INVITATION' && n.referenceId) {
      router.push(`/focus/shared/${n.referenceId}`);
    } else if (n.type === 'GOAL_REMINDER' || n.type === 'GOAL_COMPLETED') {
      router.push('/goals');
    } else if (n.type === 'SCHEDULE_REMINDER' || n.type === 'SCHEDULE_COMPLETED') {
      router.push('/schedule');
    } else if (n.type === 'STREAK_MILESTONE') {
      router.push('/analytics');
    }
  };

  if (authLoading) {
    return (
      <div className="flex items-center justify-center min-h-[60vh]">
        <div className="animate-spin rounded-full h-8 w-8 border-b-2 border-indigo-500" />
      </div>
    );
  }

  return (
    <div className="max-w-5xl mx-auto space-y-6 pb-12">
      {/* Header */}
      <div className="bg-slate-900 border border-slate-800 rounded-3xl p-6 sm:p-8 shadow-xl relative overflow-hidden">
        <div className="absolute top-0 right-0 w-80 h-80 bg-indigo-600/10 rounded-full blur-3xl pointer-events-none -mr-20 -mt-20" />

        <div className="relative z-10 flex flex-col md:flex-row md:items-center justify-between gap-4">
          <div className="space-y-1.5">
            <div className="inline-flex items-center space-x-2 px-3 py-1 bg-indigo-950/60 border border-indigo-800/60 rounded-full text-[11px] font-semibold text-indigo-400">
              <Bell className="w-3 h-3" />
              <span>Real-Time Updates</span>
            </div>
            <h1 className="text-2xl sm:text-3xl font-extrabold text-white tracking-tight">
              Notification Center
            </h1>
            <p className="text-xs sm:text-sm text-gray-400 max-w-xl">
              Stay in sync with study partner invites, goal reminders, schedule milestones, and session progress.
            </p>
          </div>

          <div className="flex items-center space-x-3">
            <button
              onClick={handleMarkAllRead}
              className="inline-flex items-center space-x-2 px-4 py-2.5 bg-slate-800 hover:bg-slate-700 border border-slate-700 text-white rounded-xl text-xs font-semibold shadow transition-all cursor-pointer"
            >
              <CheckCheck className="w-4 h-4 text-indigo-400" />
              <span>Mark all as read</span>
            </button>
          </div>
        </div>

        {/* Tab Selector */}
        <div className="mt-6 flex items-center space-x-2 border-b border-slate-800/80 pt-2">
          <button
            onClick={() => {
              setActiveTab('all');
              setPage(0);
            }}
            className={`pb-3 px-4 text-xs font-bold transition-colors relative cursor-pointer ${
              activeTab === 'all'
                ? 'text-indigo-400 border-b-2 border-indigo-500'
                : 'text-gray-400 hover:text-gray-200'
            }`}
          >
            <span>All Notifications</span>
          </button>
          <button
            onClick={() => {
              setActiveTab('unread');
              setPage(0);
            }}
            className={`pb-3 px-4 text-xs font-bold transition-colors relative cursor-pointer ${
              activeTab === 'unread'
                ? 'text-indigo-400 border-b-2 border-indigo-500'
                : 'text-gray-400 hover:text-gray-200'
            }`}
          >
            <span>Unread Only</span>
          </button>
        </div>
      </div>

      {/* Error Message */}
      {error && (
        <div className="p-4 bg-rose-950/40 border border-rose-800 text-rose-300 rounded-2xl text-xs">
          {error}
        </div>
      )}

      {/* Notifications List */}
      {loading ? (
        <div className="p-12 text-center">
          <div className="inline-block animate-spin rounded-full h-8 w-8 border-b-2 border-indigo-500 mb-3" />
          <p className="text-xs text-gray-500 font-medium">Fetching notifications...</p>
        </div>
      ) : notifications.length === 0 ? (
        <div className="bg-slate-900 border border-slate-800 rounded-3xl p-12 text-center space-y-3 shadow-lg">
          <div className="w-12 h-12 rounded-2xl bg-slate-800 border border-slate-700/80 flex items-center justify-center mx-auto text-gray-400">
            <Inbox className="w-6 h-6" />
          </div>
          <h3 className="text-base font-bold text-white">No notifications</h3>
          <p className="text-xs text-gray-400 max-w-sm mx-auto">
            {activeTab === 'unread'
              ? "You're completely caught up! There are no unread notifications."
              : 'You have no notifications yet. Activity and partner invitations will appear here.'}
          </p>
        </div>
      ) : (
        <div className="space-y-3">
          {notifications.map((n) => (
            <div
              key={n.id}
              className={`p-4 sm:p-5 rounded-2xl border transition-all flex flex-col sm:flex-row items-start sm:items-center justify-between gap-4 shadow-md ${
                !n.read
                  ? 'bg-slate-900/90 border-indigo-800/80 shadow-indigo-950/20'
                  : 'bg-slate-900/50 border-slate-800 hover:border-slate-700/80'
              }`}
            >
              <div className="flex items-start space-x-3.5 flex-1 min-w-0">
                <div className="mt-0.5 w-10 h-10 rounded-2xl bg-slate-800 border border-slate-700 flex items-center justify-center shrink-0 shadow-sm">
                  {getNotifIcon(n.type)}
                </div>
                <div className="space-y-1 flex-1 min-w-0">
                  <div className="flex items-center space-x-2">
                    <h4 className={`text-sm font-bold truncate ${!n.read ? 'text-white' : 'text-gray-300'}`}>
                      {n.title}
                    </h4>
                    {!n.read && (
                      <span className="w-2 h-2 rounded-full bg-indigo-500 shrink-0 ring-4 ring-indigo-950" />
                    )}
                  </div>
                  <p className="text-xs text-gray-400 leading-relaxed">{n.message}</p>
                  <span className="text-[10px] text-gray-500 block font-mono">
                    {formatTimestamp(n.createdAt)}
                  </span>
                </div>
              </div>

              {/* Actions */}
              <div className="flex items-center space-x-2 self-end sm:self-center shrink-0">
                <button
                  onClick={() => handleActionClick(n)}
                  className="px-3 py-1.5 bg-indigo-600/20 hover:bg-indigo-600 border border-indigo-600/40 hover:border-indigo-600 text-indigo-300 hover:text-white rounded-xl text-xs font-semibold inline-flex items-center space-x-1.5 transition-colors cursor-pointer"
                >
                  <span>View</span>
                  <ExternalLink className="w-3 h-3" />
                </button>

                {!n.read && (
                  <button
                    onClick={() => handleMarkRead(n.id)}
                    className="p-1.5 text-gray-400 hover:text-white hover:bg-slate-800 rounded-lg transition-colors cursor-pointer"
                    title="Mark as read"
                  >
                    <Check className="w-4 h-4" />
                  </button>
                )}

                <button
                  onClick={() => handleDelete(n.id)}
                  className="p-1.5 text-gray-400 hover:text-rose-400 hover:bg-rose-950/40 rounded-lg transition-colors cursor-pointer"
                  title="Delete notification"
                >
                  <Trash2 className="w-4 h-4" />
                </button>
              </div>
            </div>
          ))}

          {/* Pagination Controls */}
          {totalPages > 1 && (
            <div className="pt-4 flex items-center justify-between text-xs text-gray-400">
              <span>
                Showing page {page + 1} of {totalPages} ({totalElements} total)
              </span>
              <div className="flex items-center space-x-2">
                <button
                  onClick={() => setPage((prev) => Math.max(0, prev - 1))}
                  disabled={page === 0}
                  className="p-2 rounded-xl bg-slate-900 border border-slate-800 hover:bg-slate-800 disabled:opacity-40 disabled:cursor-not-allowed cursor-pointer"
                >
                  <ChevronLeft className="w-4 h-4" />
                </button>
                <button
                  onClick={() => setPage((prev) => Math.min(totalPages - 1, prev + 1))}
                  disabled={page >= totalPages - 1}
                  className="p-2 rounded-xl bg-slate-900 border border-slate-800 hover:bg-slate-800 disabled:opacity-40 disabled:cursor-not-allowed cursor-pointer"
                >
                  <ChevronRight className="w-4 h-4" />
                </button>
              </div>
            </div>
          )}
        </div>
      )}
    </div>
  );
}
