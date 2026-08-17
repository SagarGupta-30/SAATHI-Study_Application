'use client';

import React, { useState, useRef, useEffect, useCallback } from 'react';
import Link from 'next/link';
import { usePathname, useRouter } from 'next/navigation';
import { useAuth } from '@/lib/auth/AuthContext';
import { useTheme } from '@/lib/theme/ThemeProvider';
import { useWebSocket } from '@/lib/websocket/WebSocketContext';
import {
  NotificationDto,
  getNotifications,
  markNotificationAsRead,
  markAllNotificationsAsRead
} from '@/lib/api/client';
import {
  Menu,
  Sun,
  Moon,
  Laptop,
  User,
  BookMarked,
  LogOut,
  ChevronDown,
  Bell,
  CheckCheck,
  Sparkles,
  Users,
  Target,
  Calendar,
  Flame,
  ArrowRight
} from 'lucide-react';

interface HeaderProps {
  onMenuClick?: () => void;
}

export function Header({ onMenuClick }: HeaderProps) {
  const pathname = usePathname();
  const router = useRouter();
  const { user, logout } = useAuth();
  const { theme, setTheme } = useTheme();
  const { unreadNotifCount, refreshUnreadCount, latestNotification } = useWebSocket();

  const [dropdownOpen, setDropdownOpen] = useState(false);
  const [themeDropdownOpen, setThemeDropdownOpen] = useState(false);
  const [notifDropdownOpen, setNotifDropdownOpen] = useState(false);
  const [recentNotifications, setRecentNotifications] = useState<NotificationDto[]>([]);
  const [isLoadingNotifs, setIsLoadingNotifs] = useState(false);

  const dropdownRef = useRef<HTMLDivElement>(null);
  const themeRef = useRef<HTMLDivElement>(null);
  const notifRef = useRef<HTMLDivElement>(null);

  const loadRecentNotifs = useCallback(async () => {
    setIsLoadingNotifs(true);
    try {
      const res = await getNotifications(false, 0, 5);
      if (res.data?.content) {
        setRecentNotifications(res.data.content);
      }
    } catch {
      // Offline fallback
    } finally {
      setIsLoadingNotifs(false);
    }
  }, []);

  useEffect(() => {
    if (notifDropdownOpen) {
      loadRecentNotifs();
    }
  }, [notifDropdownOpen, loadRecentNotifs]);

  // When a new WebSocket notification arrives, refresh
  useEffect(() => {
    if (latestNotification) {
      setRecentNotifications((prev) => [latestNotification, ...prev.slice(0, 4)]);
    }
  }, [latestNotification]);

  useEffect(() => {
    function handleClickOutside(event: MouseEvent) {
      if (dropdownRef.current && !dropdownRef.current.contains(event.target as Node)) {
        setDropdownOpen(false);
      }
      if (themeRef.current && !themeRef.current.contains(event.target as Node)) {
        setThemeDropdownOpen(false);
      }
      if (notifRef.current && !notifRef.current.contains(event.target as Node)) {
        setNotifDropdownOpen(false);
      }
    }
    document.addEventListener('mousedown', handleClickOutside);
    return () => document.removeEventListener('mousedown', handleClickOutside);
  }, []);

  const getPageTitle = () => {
    if (pathname === '/dashboard') return 'Dashboard';
    if (pathname === '/profile') return 'User Profile';
    if (pathname === '/subjects') return 'My Subjects';
    if (pathname === '/analytics') return 'Study Insights';
    if (pathname === '/notifications') return 'Notifications';
    if (pathname === '/activity') return 'Activity Feed';
    if (pathname === '/focus') return 'Focus Timer';
    if (pathname === '/goals') return 'Goals';
    if (pathname === '/schedule') return 'Schedule';
    if (pathname === '/partner') return 'Study Partners';
    return 'Saathi';
  };

  const handleLogout = async () => {
    await logout();
    router.push('/login');
  };

  const handleMarkRead = async (id: string, e: React.MouseEvent) => {
    e.stopPropagation();
    try {
      await markNotificationAsRead(id);
      setRecentNotifications((prev) =>
        prev.map((n) => (n.id === id ? { ...n, read: true } : n))
      );
      refreshUnreadCount();
    } catch {
      // Ignored
    }
  };

  const handleMarkAllRead = async () => {
    try {
      await markAllNotificationsAsRead();
      setRecentNotifications((prev) => prev.map((n) => ({ ...n, read: true })));
      refreshUnreadCount();
    } catch {
      // Ignored
    }
  };

  const getNotifIcon = (type: string) => {
    switch (type) {
      case 'PARTNER_REQUEST':
      case 'PARTNER_ACCEPTED':
        return <Users className="w-3.5 h-3.5 text-indigo-400" />;
      case 'STUDY_INVITATION':
      case 'STUDY_STARTED':
      case 'STUDY_COMPLETED':
        return <Sparkles className="w-3.5 h-3.5 text-sky-400" />;
      case 'GOAL_REMINDER':
      case 'GOAL_COMPLETED':
        return <Target className="w-3.5 h-3.5 text-purple-400" />;
      case 'SCHEDULE_REMINDER':
      case 'SCHEDULE_COMPLETED':
      case 'SCHEDULE_SKIPPED':
        return <Calendar className="w-3.5 h-3.5 text-emerald-400" />;
      case 'STREAK_MILESTONE':
        return <Flame className="w-3.5 h-3.5 text-amber-400" />;
      default:
        return <Bell className="w-3.5 h-3.5 text-gray-400" />;
    }
  };

  const formatTimeAgo = (dateStr: string) => {
    try {
      const diff = (Date.now() - new Date(dateStr).getTime()) / 1000;
      if (diff < 60) return 'Just now';
      if (diff < 3600) return `${Math.floor(diff / 60)}m ago`;
      if (diff < 86400) return `${Math.floor(diff / 3600)}h ago`;
      return `${Math.floor(diff / 86400)}d ago`;
    } catch {
      return '';
    }
  };

  const userInitials = user
    ? `${user.firstName[0] || ''}${user.lastName[0] || ''}`.toUpperCase()
    : 'U';

  return (
    <header className="h-16 bg-slate-900 border-b border-slate-800 px-6 flex items-center justify-between sticky top-0 z-30">
      {/* Page Title & Mobile Toggle */}
      <div className="flex items-center space-x-4">
        <button
          onClick={onMenuClick}
          className="lg:hidden p-2 rounded-lg text-gray-400 hover:text-white hover:bg-slate-800 transition-colors"
          aria-label="Open Mobile Sidebar"
        >
          <Menu className="w-5 h-5" />
        </button>

        <div>
          <h1 className="text-base font-bold text-white tracking-tight">{getPageTitle()}</h1>
        </div>
      </div>

      {/* Action Controls */}
      <div className="flex items-center space-x-3 sm:space-x-4">
        {/* Notification Bell */}
        <div className="relative" ref={notifRef}>
          <button
            onClick={() => setNotifDropdownOpen(!notifDropdownOpen)}
            className="p-2 rounded-lg text-gray-400 hover:text-white hover:bg-slate-800 transition-colors relative cursor-pointer"
            title="Notifications"
          >
            <Bell className="w-4 h-4" />
            {unreadNotifCount > 0 && (
              <span className="absolute top-1 right-1 flex h-4 w-4 items-center justify-center rounded-full bg-indigo-500 text-[9px] font-extrabold text-white shadow-sm ring-2 ring-slate-900 animate-pulse">
                {unreadNotifCount > 9 ? '9+' : unreadNotifCount}
              </span>
            )}
          </button>

          {/* Notification Dropdown Panel */}
          {notifDropdownOpen && (
            <div className="absolute right-0 mt-2 w-80 sm:w-96 bg-slate-900 border border-slate-800 rounded-2xl shadow-2xl z-50 divide-y divide-slate-800 overflow-hidden animate-in fade-in slide-in-from-top-2">
              {/* Header */}
              <div className="p-3.5 px-4 flex items-center justify-between bg-slate-950/60">
                <div className="flex items-center space-x-2">
                  <span className="text-xs font-bold text-white">Notifications</span>
                  {unreadNotifCount > 0 && (
                    <span className="bg-indigo-950 text-indigo-300 border border-indigo-800 text-[10px] font-bold px-1.5 py-0.2 rounded-full">
                      {unreadNotifCount} new
                    </span>
                  )}
                </div>
                {unreadNotifCount > 0 && (
                  <button
                    onClick={handleMarkAllRead}
                    className="text-[11px] font-semibold text-indigo-400 hover:text-indigo-300 flex items-center space-x-1 cursor-pointer"
                  >
                    <CheckCheck className="w-3 h-3" />
                    <span>Mark all read</span>
                  </button>
                )}
              </div>

              {/* Notification List */}
              <div className="max-h-80 overflow-y-auto divide-y divide-slate-800/60">
                {isLoadingNotifs ? (
                  <div className="p-6 text-center text-xs text-gray-500">Loading notifications...</div>
                ) : recentNotifications.length === 0 ? (
                  <div className="p-8 text-center space-y-1">
                    <p className="text-xs text-gray-400 font-medium">All caught up!</p>
                    <p className="text-[11px] text-gray-600">No recent notifications</p>
                  </div>
                ) : (
                  recentNotifications.map((n) => (
                    <div
                      key={n.id}
                      onClick={() => {
                        if (!n.read) handleMarkRead(n.id, { stopPropagation: () => {} } as any);
                        if (n.type === 'PARTNER_REQUEST') router.push('/partner');
                        else if (n.type === 'STUDY_INVITATION') router.push(`/focus/shared/${n.referenceId}`);
                        else if (n.type === 'GOAL_REMINDER') router.push('/goals');
                        else if (n.type === 'SCHEDULE_REMINDER') router.push('/schedule');
                        setNotifDropdownOpen(false);
                      }}
                      className={`p-3.5 px-4 flex items-start space-x-3 hover:bg-slate-800/60 transition-colors cursor-pointer ${
                        !n.read ? 'bg-indigo-950/20' : ''
                      }`}
                    >
                      <div className="mt-0.5 w-7 h-7 rounded-xl bg-slate-800 border border-slate-700/60 flex items-center justify-center shrink-0">
                        {getNotifIcon(n.type)}
                      </div>
                      <div className="flex-1 min-w-0 space-y-0.5">
                        <div className="flex items-center justify-between gap-1">
                          <h5 className={`text-xs truncate ${!n.read ? 'font-bold text-white' : 'font-medium text-gray-300'}`}>
                            {n.title}
                          </h5>
                          <span className="text-[10px] text-gray-500 shrink-0 font-mono">
                            {formatTimeAgo(n.createdAt)}
                          </span>
                        </div>
                        <p className="text-[11px] text-gray-400 line-clamp-2 leading-relaxed">
                          {n.message}
                        </p>
                      </div>
                      {!n.read && (
                        <span className="w-2 h-2 rounded-full bg-indigo-500 shrink-0 mt-1.5" />
                      )}
                    </div>
                  ))
                )}
              </div>

              {/* Footer */}
              <div className="p-2.5 px-4 bg-slate-950/60 text-center">
                <Link
                  href="/notifications"
                  onClick={() => setNotifDropdownOpen(false)}
                  className="text-xs font-semibold text-indigo-400 hover:text-indigo-300 inline-flex items-center space-x-1"
                >
                  <span>View All Notifications</span>
                  <ArrowRight className="w-3.5 h-3.5" />
                </Link>
              </div>
            </div>
          )}
        </div>

        {/* Theme Selector */}
        <div className="relative" ref={themeRef}>
          <button
            onClick={() => setThemeDropdownOpen(!themeDropdownOpen)}
            className="p-2 rounded-lg text-gray-400 hover:text-white hover:bg-slate-800 transition-colors cursor-pointer"
            title="Toggle Theme"
          >
            {theme === 'light' && <Sun className="w-4 h-4 text-amber-400" />}
            {theme === 'dark' && <Moon className="w-4 h-4 text-indigo-400" />}
            {theme === 'system' && <Laptop className="w-4 h-4 text-sky-400" />}
          </button>

          {themeDropdownOpen && (
            <div className="absolute right-0 mt-2 w-36 bg-slate-900 border border-slate-800 rounded-xl shadow-xl py-1 text-xs z-50">
              <button
                onClick={() => { setTheme('light'); setThemeDropdownOpen(false); }}
                className={`w-full flex items-center space-x-2 px-3 py-2 text-left hover:bg-slate-800 ${
                  theme === 'light' ? 'text-indigo-400 font-semibold' : 'text-gray-300'
                }`}
              >
                <Sun className="w-3.5 h-3.5" />
                <span>Light</span>
              </button>
              <button
                onClick={() => { setTheme('dark'); setThemeDropdownOpen(false); }}
                className={`w-full flex items-center space-x-2 px-3 py-2 text-left hover:bg-slate-800 ${
                  theme === 'dark' ? 'text-indigo-400 font-semibold' : 'text-gray-300'
                }`}
              >
                <Moon className="w-3.5 h-3.5" />
                <span>Dark</span>
              </button>
              <button
                onClick={() => { setTheme('system'); setThemeDropdownOpen(false); }}
                className={`w-full flex items-center space-x-2 px-3 py-2 text-left hover:bg-slate-800 ${
                  theme === 'system' ? 'text-indigo-400 font-semibold' : 'text-gray-300'
                }`}
              >
                <Laptop className="w-3.5 h-3.5" />
                <span>System</span>
              </button>
            </div>
          )}
        </div>

        {/* User Profile Menu */}
        <div className="relative" ref={dropdownRef}>
          <button
            onClick={() => setDropdownOpen(!dropdownOpen)}
            className="flex items-center space-x-3 p-1.5 rounded-lg hover:bg-slate-800 transition-colors cursor-pointer"
          >
            <div className="w-8 h-8 rounded-full bg-gradient-to-tr from-indigo-600 to-sky-500 flex items-center justify-center text-white font-bold text-xs shadow-md">
              {userInitials}
            </div>
            <div className="hidden sm:block text-left">
              <span className="text-xs font-semibold text-white block leading-tight">
                {user?.displayName || user?.firstName}
              </span>
              <span className="text-[10px] text-gray-400 block leading-tight">
                {user?.email}
              </span>
            </div>
            <ChevronDown className="w-4 h-4 text-gray-400 hidden sm:block" />
          </button>

          {dropdownOpen && (
            <div className="absolute right-0 mt-2 w-48 bg-slate-900 border border-slate-800 rounded-xl shadow-xl py-1 text-xs z-50 divide-y divide-slate-800">
              <div className="px-4 py-2.5">
                <p className="font-bold text-white">{user?.firstName} {user?.lastName}</p>
                <p className="text-[11px] text-gray-400 truncate">{user?.email}</p>
              </div>

              <div className="py-1">
                <Link
                  href="/profile"
                  onClick={() => setDropdownOpen(false)}
                  className="flex items-center space-x-2 px-4 py-2 text-gray-300 hover:bg-slate-800 hover:text-white"
                >
                  <User className="w-4 h-4 text-indigo-400" />
                  <span>My Profile</span>
                </Link>
                <Link
                  href="/subjects"
                  onClick={() => setDropdownOpen(false)}
                  className="flex items-center space-x-2 px-4 py-2 text-gray-300 hover:bg-slate-800 hover:text-white"
                >
                  <BookMarked className="w-4 h-4 text-indigo-400" />
                  <span>Subjects</span>
                </Link>
              </div>

              <div className="py-1">
                <button
                  onClick={handleLogout}
                  className="w-full flex items-center space-x-2 px-4 py-2 text-rose-400 hover:bg-rose-950/40 text-left cursor-pointer"
                >
                  <LogOut className="w-4 h-4" />
                  <span>Sign Out</span>
                </button>
              </div>
            </div>
          )}
        </div>
      </div>
    </header>
  );
}
