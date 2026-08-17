'use client';

import React, { useState, useEffect } from 'react';
import { useRouter } from 'next/navigation';
import { useAuth } from '@/lib/auth/AuthContext';
import { WebSocketProvider } from '@/lib/websocket/WebSocketContext';
import { StudyInvitationModal } from '@/components/shared/StudyInvitationModal';
import { Sidebar } from './Sidebar';
import { Header } from './Header';
import { Loader2 } from 'lucide-react';

export function AppLayout({ children }: { children: React.ReactNode }) {
  const { user, isLoading } = useAuth();
  const router = useRouter();
  const [mobileOpen, setMobileOpen] = useState(false);

  useEffect(() => {
    if (!isLoading && !user) {
      router.push('/login');
    }
  }, [user, isLoading, router]);

  if (isLoading || !user) {
    return (
      <div className="min-h-screen flex items-center justify-center bg-[#0b0f17] text-gray-400 text-sm">
        <div className="flex items-center space-x-2">
          <Loader2 className="w-5 h-5 animate-spin text-indigo-500" />
          <span>Loading Saathi Workspace...</span>
        </div>
      </div>
    );
  }

  return (
    <WebSocketProvider>
      <div className="min-h-screen bg-[#0b0f17] text-gray-100 flex">
        {/* Sidebar Navigation */}
        <Sidebar mobileOpen={mobileOpen} setMobileOpen={setMobileOpen} />

        {/* Main Content Area */}
        <div className="flex-1 flex flex-col lg:pl-64 min-w-0">
          <Header onMenuClick={() => setMobileOpen(true)} />
          <main className="flex-1 p-6 md:p-8 max-w-7xl w-full mx-auto space-y-8">
            {children}
          </main>
        </div>

        {/* Global Floating Study Invitation Modal */}
        <StudyInvitationModal />
      </div>
    </WebSocketProvider>
  );
}
