'use client';

import React from 'react';
import { useWebSocket } from '@/lib/websocket/WebSocketContext';
import { Users, Clock, Sparkles, Check, X } from 'lucide-react';

export function StudyInvitationModal() {
  const { incomingInvitation, acceptInvitation, declineInvitation, clearInvitation } = useWebSocket();

  if (!incomingInvitation) return null;

  const formatMinutes = (sec: number) => {
    return `${Math.round(sec / 60)} min`;
  };

  return (
    <div className="fixed bottom-6 right-6 z-50 max-w-sm w-full animate-in slide-in-from-bottom-5 duration-300">
      <div className="bg-slate-900 border-2 border-indigo-500 rounded-2xl p-5 shadow-2xl shadow-indigo-950/80 space-y-4">
        {/* Header */}
        <div className="flex items-start justify-between">
          <div className="flex items-center space-x-2.5">
            <div className="w-8 h-8 rounded-xl bg-indigo-950 border border-indigo-700 flex items-center justify-center text-indigo-400">
              <Users className="w-4 h-4" />
            </div>
            <div>
              <span className="text-[10px] font-bold text-indigo-400 uppercase tracking-wider block">
                Study Invitation
              </span>
              <h4 className="text-sm font-bold text-white leading-tight">
                {incomingInvitation.hostDisplayName}
              </h4>
            </div>
          </div>
          <button
            onClick={clearInvitation}
            className="text-gray-500 hover:text-white p-1 rounded-lg hover:bg-slate-800 transition-colors"
          >
            <X className="w-4 h-4" />
          </button>
        </div>

        {/* Details */}
        <div className="bg-slate-950/80 border border-slate-800 rounded-xl p-3.5 space-y-2 text-xs">
          <div className="flex items-center justify-between text-gray-300 font-semibold">
            <div className="flex items-center space-x-1.5">
              <span
                className="w-2 h-2 rounded-full"
                style={{ backgroundColor: incomingInvitation.subjectColor || '#4F46E5' }}
              />
              <span>{incomingInvitation.subjectName || 'Shared Study'}</span>
            </div>
            <div className="flex items-center space-x-1 text-indigo-300 font-mono">
              <Clock className="w-3.5 h-3.5" />
              <span>{formatMinutes(incomingInvitation.plannedDurationSeconds)}</span>
            </div>
          </div>

          {incomingInvitation.objective && (
            <p className="text-[11px] text-gray-400 italic">
              &quot;{incomingInvitation.objective}&quot;
            </p>
          )}
        </div>

        {/* Action Buttons */}
        <div className="flex items-center space-x-2 pt-1">
          <button
            onClick={() => acceptInvitation(incomingInvitation.sharedSessionId)}
            className="flex-1 bg-indigo-600 hover:bg-indigo-500 text-white font-bold text-xs py-2.5 rounded-xl transition-all flex items-center justify-center space-x-1.5 shadow-md shadow-indigo-600/30 cursor-pointer"
          >
            <Check className="w-3.5 h-3.5" />
            <span>Accept & Join</span>
          </button>
          <button
            onClick={() => declineInvitation(incomingInvitation.sharedSessionId)}
            className="bg-slate-800 hover:bg-slate-700 text-gray-400 hover:text-rose-400 font-semibold text-xs px-4 py-2.5 rounded-xl border border-slate-700 transition-colors cursor-pointer"
          >
            <span>Decline</span>
          </button>
        </div>
      </div>
    </div>
  );
}
