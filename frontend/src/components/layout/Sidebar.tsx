'use client';

import React from 'react';
import Link from 'next/link';
import { usePathname } from 'next/navigation';
import { useAuth } from '@/lib/auth/AuthContext';
import {
  BookOpen,
  LayoutDashboard,
  Clock,
  Calendar,
  Target,
  Users,
  BarChart3,
  BookMarked,
  User,
  LogOut,
  X,
  Activity,
  Bell,
  Compass
} from 'lucide-react';

interface SidebarProps {
  mobileOpen?: boolean;
  setMobileOpen?: (open: boolean) => void;
}

export function Sidebar({ mobileOpen = false, setMobileOpen }: SidebarProps) {
  const pathname = usePathname();
  const { logout } = useAuth();

  const handleLogout = async () => {
    await logout();
  };

  const navGroups = [
    {
      title: 'MAIN',
      items: [
        { name: 'Dashboard', href: '/dashboard', icon: LayoutDashboard, status: 'active' },
        { name: 'Activity Feed', href: '/activity', icon: Activity, status: 'active' },
        { name: 'Notifications', href: '/notifications', icon: Bell, status: 'active' },
      ],
    },
    {
      title: 'STUDY',
      items: [
        { name: 'Daily Plan', href: '/planning', icon: Compass, status: 'active' },
        { name: 'Focus Timer', href: '/focus', icon: Clock, status: 'active' },
        { name: 'Schedule', href: '/schedule', icon: Calendar, status: 'active' },
        { name: 'Goals', href: '/goals', icon: Target, status: 'active' },
      ],
    },

    {
      title: 'CONNECT',
      items: [
        { name: 'Study Partner', href: '/partner', icon: Users, status: 'active' },
      ],
    },
    {
      title: 'INSIGHTS',
      items: [
        { name: 'Analytics', href: '/analytics', icon: BarChart3, status: 'active' },
        { name: 'Subjects', href: '/subjects', icon: BookMarked, status: 'active' },
      ],
    },
  ];

  return (
    <>
      {/* Mobile Backdrop */}
      {mobileOpen && (
        <div
          className="fixed inset-0 z-40 bg-black/60 backdrop-blur-sm lg:hidden"
          onClick={() => setMobileOpen && setMobileOpen(false)}
        />
      )}

      {/* Sidebar Container */}
      <aside
        className={`fixed top-0 bottom-0 left-0 z-50 w-64 bg-slate-900 border-r border-slate-800 flex flex-col transition-transform duration-300 lg:translate-x-0 ${
          mobileOpen ? 'translate-x-0' : '-translate-x-full'
        }`}
      >
        {/* Brand Header */}
        <div className="h-16 px-6 flex items-center justify-between border-b border-slate-800 shrink-0">
          <Link
            href="/dashboard"
            className="flex items-center space-x-3 group"
            onClick={() => setMobileOpen && setMobileOpen(false)}
          >
            <div className="w-8 h-8 rounded-lg bg-gradient-to-tr from-indigo-600 to-sky-500 flex items-center justify-center shadow-md shadow-indigo-500/20 group-hover:scale-105 transition-transform">
              <BookOpen className="w-4 h-4 text-white" />
            </div>
            <div>
              <span className="text-lg font-bold tracking-tight text-white block leading-tight">Saathi</span>
              <span className="text-[10px] text-gray-400 block tracking-tight">Study together. Grow together.</span>
            </div>
          </Link>

          <button
            onClick={() => setMobileOpen && setMobileOpen(false)}
            className="lg:hidden p-1 rounded-lg text-gray-400 hover:text-white hover:bg-slate-800"
          >
            <X className="w-5 h-5" />
          </button>
        </div>

        {/* Navigation List */}
        <div className="flex-1 overflow-y-auto px-4 py-6 space-y-6">
          {navGroups.map((group) => (
            <div key={group.title} className="space-y-2">
              <h4 className="px-3 text-[10px] font-bold text-gray-400 tracking-wider uppercase">
                {group.title}
              </h4>
              <div className="space-y-1">
                {group.items.map((item) => {
                  const Icon = item.icon;
                  const isActive = pathname === item.href;
                  const isFunctional = item.status === 'active';

                  if (!isFunctional) {
                    return (
                      <div
                        key={item.name}
                        className="flex items-center justify-between px-3 py-2 rounded-lg text-xs font-medium text-gray-500 cursor-not-allowed group opacity-75"
                        title="Feature Coming Soon in upcoming release"
                      >
                        <div className="flex items-center space-x-3">
                          <Icon className="w-4 h-4 text-gray-600" />
                          <span>{item.name}</span>
                        </div>
                        <span className="text-[9px] font-semibold bg-slate-800 text-gray-400 px-1.5 py-0.5 rounded">
                          Soon
                        </span>
                      </div>
                    );
                  }

                  return (
                    <Link
                      key={item.name}
                      href={item.href}
                      onClick={() => setMobileOpen && setMobileOpen(false)}
                      className={`flex items-center space-x-3 px-3 py-2.5 rounded-lg text-xs font-medium transition-colors ${
                        isActive
                          ? 'bg-indigo-600 text-white shadow-md shadow-indigo-600/20'
                          : 'text-gray-300 hover:bg-slate-800 hover:text-white'
                      }`}
                    >
                      <Icon className={`w-4 h-4 ${isActive ? 'text-white' : 'text-indigo-400'}`} />
                      <span>{item.name}</span>
                    </Link>
                  );
                })}
              </div>
            </div>
          ))}
        </div>

        {/* Bottom Footer Actions */}
        <div className="p-4 border-t border-slate-800 space-y-1 shrink-0 bg-slate-950/40">
          <Link
            href="/profile"
            onClick={() => setMobileOpen && setMobileOpen(false)}
            className={`flex items-center space-x-3 px-3 py-2.5 rounded-lg text-xs font-medium transition-colors ${
              pathname === '/profile'
                ? 'bg-indigo-600 text-white'
                : 'text-gray-300 hover:bg-slate-800 hover:text-white'
            }`}
          >
            <User className="w-4 h-4 text-indigo-400" />
            <span>My Profile</span>
          </Link>

          <button
            onClick={handleLogout}
            className="w-full flex items-center space-x-3 px-3 py-2.5 rounded-lg text-xs font-medium text-rose-400 hover:bg-rose-950/40 hover:text-rose-300 transition-colors cursor-pointer"
          >
            <LogOut className="w-4 h-4" />
            <span>Sign Out</span>
          </button>
        </div>
      </aside>
    </>
  );
}
