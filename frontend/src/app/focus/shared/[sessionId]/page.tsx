'use client';

import React, { useState, useEffect, useCallback, useRef } from 'react';
import Link from 'next/link';
import { useParams, useRouter } from 'next/navigation';
import { AppLayout } from '@/components/layout/AppLayout';
import { useAuth } from '@/lib/auth/AuthContext';
import {
  SharedStudySessionDto,
  SharedSessionSyncEvent,
  getSharedSession,
  pauseSharedSession,
  resumeSharedSession,
  finishSharedSession,
  leaveSharedSession,
  getWebSocketUrl,
  getAccessToken
} from '@/lib/api/client';
import {
  Users,
  Play,
  Pause,
  CheckCircle2,
  XCircle,
  Clock,
  Sparkles,
  ArrowLeft,
  AlertCircle,
  Loader2,
  LogOut,
  ShieldAlert
} from 'lucide-react';

export default function SharedFocusSessionPage() {
  const params = useParams();
  const router = useRouter();
  const sessionId = params?.sessionId as string;
  const { user } = useAuth();

  const [session, setSession] = useState<SharedStudySessionDto | null>(null);
  const [secondsRemaining, setSecondsRemaining] = useState<number>(1500);
  const [isLoading, setIsLoading] = useState<boolean>(true);
  const [actionLoading, setActionLoading] = useState<boolean>(false);
  const [error, setError] = useState<string | null>(null);

  const socketRef = useRef<WebSocket | null>(null);

  // 1. Calculate authoritative seconds remaining
  const calculateRemaining = useCallback((s: SharedStudySessionDto) => {
    if (s.sessionState === 'WAITING') {
      return s.plannedDurationSeconds;
    }
    if (s.sessionState === 'COMPLETED' || s.sessionState === 'CANCELLED') {
      return 0;
    }
    if (s.sessionState === 'ACTIVE' && s.actualStartTime) {
      const startEpoch = new Date(s.actualStartTime).getTime() / 1000;
      const nowEpoch = Date.now() / 1000;
      const elapsed = nowEpoch - startEpoch - (s.totalPausedDurationSeconds || 0);
      return Math.max(0, Math.round(s.plannedDurationSeconds - elapsed));
    }
    if (s.sessionState === 'PAUSED' && s.actualStartTime && s.lastPausedAt) {
      const startEpoch = new Date(s.actualStartTime).getTime() / 1000;
      const pauseEpoch = new Date(s.lastPausedAt).getTime() / 1000;
      const elapsed = pauseEpoch - startEpoch - (s.totalPausedDurationSeconds || 0);
      return Math.max(0, Math.round(s.plannedDurationSeconds - elapsed));
    }
    return s.plannedDurationSeconds;
  }, []);

  // 2. Load Session initial state
  const loadSession = useCallback(async () => {
    if (!sessionId) return;
    setIsLoading(true);
    setError(null);
    try {
      const res = await getSharedSession(sessionId);
      setSession(res.data);
      setSecondsRemaining(calculateRemaining(res.data));
    } catch (err: unknown) {
      setError(err instanceof Error ? err.message : 'Failed to load shared session');
    } finally {
      setIsLoading(false);
    }
  }, [sessionId, calculateRemaining]);

  useEffect(() => {
    loadSession();
  }, [loadSession]);

  // 3. Real-time timer countdown
  useEffect(() => {
    if (!session || session.sessionState !== 'ACTIVE') return;

    const interval = setInterval(() => {
      setSecondsRemaining((prev) => {
        if (prev <= 1) {
          clearInterval(interval);
          return 0;
        }
        return prev - 1;
      });
    }, 1000);

    return () => clearInterval(interval);
  }, [session]);

  // 4. WebSocket topic subscription for real-time state sync
  useEffect(() => {
    if (!sessionId || typeof window === 'undefined') return;

    try {
      const wsUrl = getWebSocketUrl();
      const ws = new WebSocket(wsUrl);
      socketRef.current = ws;

      ws.onopen = () => {
        const token = getAccessToken();
        const authHeader = token ? `Authorization:Bearer ${token}\n` : '';
        const connectFrame = `CONNECT\naccept-version:1.2,1.1,1.0\n${authHeader}\n\0`;
        ws.send(connectFrame);
      };

      ws.onmessage = (evt) => {
        const text = typeof evt.data === 'string' ? evt.data : '';
        if (text.startsWith('CONNECTED')) {
          const subFrame = `SUBSCRIBE\nid:sub-shared-${sessionId}\ndestination:/topic/shared-sessions/${sessionId}\n\n\0`;
          ws.send(subFrame);
        } else if (text.startsWith('MESSAGE')) {
          const bodyIndex = text.indexOf('\n\n');
          if (bodyIndex !== -1) {
            const body = text.substring(bodyIndex + 2).replace(/\0$/, '').trim();
            if (body) {
              try {
                const event = JSON.parse(body) as SharedSessionSyncEvent;
                if (event.session) {
                  setSession(event.session);
                  setSecondsRemaining(calculateRemaining(event.session));
                }
              } catch {
                // Ignore parse errors
              }
            }
          }
        }
      };
    } catch {
      // Ignore ws connection errors
    }

    return () => {
      if (socketRef.current) socketRef.current.close();
    };
  }, [sessionId, calculateRemaining]);

  // Host & Participant Actions
  const isHost = session?.hostId === user?.id;

  const handlePause = async () => {
    if (!sessionId) return;
    setActionLoading(true);
    try {
      const res = await pauseSharedSession(sessionId);
      setSession(res.data);
    } catch (err: unknown) {
      setError(err instanceof Error ? err.message : 'Failed to pause session');
    } finally {
      setActionLoading(false);
    }
  };

  const handleResume = async () => {
    if (!sessionId) return;
    setActionLoading(true);
    try {
      const res = await resumeSharedSession(sessionId);
      setSession(res.data);
    } catch (err: unknown) {
      setError(err instanceof Error ? err.message : 'Failed to resume session');
    } finally {
      setActionLoading(false);
    }
  };

  const handleFinish = async () => {
    if (!sessionId) return;
    if (!window.confirm('Complete and finish this shared study session?')) return;
    setActionLoading(true);
    try {
      const res = await finishSharedSession(sessionId);
      setSession(res.data);
    } catch (err: unknown) {
      setError(err instanceof Error ? err.message : 'Failed to finish session');
    } finally {
      setActionLoading(false);
    }
  };

  const handleLeave = async () => {
    if (!sessionId) return;
    if (!window.confirm('Leave this shared focus session? Your study time will be saved.')) return;
    setActionLoading(true);
    try {
      await leaveSharedSession(sessionId);
      router.push('/dashboard');
    } catch (err: unknown) {
      setError(err instanceof Error ? err.message : 'Failed to leave session');
    } finally {
      setActionLoading(false);
    }
  };

  const formatTimer = (totalSeconds: number) => {
    const mins = Math.floor(totalSeconds / 60);
    const secs = totalSeconds % 60;
    return `${mins.toString().padStart(2, '0')}:${secs.toString().padStart(2, '0')}`;
  };

  const calculateProgress = () => {
    if (!session || session.plannedDurationSeconds <= 0) return 0;
    const progress = ((session.plannedDurationSeconds - secondsRemaining) / session.plannedDurationSeconds) * 100;
    return Math.min(100, Math.max(0, progress));
  };

  return (
    <AppLayout>
      <div className="max-w-4xl mx-auto space-y-8">
        {/* Back Link */}
        <Link
          href="/dashboard"
          className="inline-flex items-center space-x-1.5 text-xs font-semibold text-gray-400 hover:text-white transition-colors"
        >
          <ArrowLeft className="w-3.5 h-3.5" />
          <span>Back to Dashboard</span>
        </Link>

        {error && (
          <div className="bg-rose-950/60 border border-rose-800/60 rounded-xl p-4 flex items-center space-x-3 text-xs text-rose-300">
            <AlertCircle className="w-4 h-4 shrink-0" />
            <span>{error}</span>
          </div>
        )}

        {isLoading ? (
          <div className="min-h-[400px] flex items-center justify-center text-gray-400">
            <Loader2 className="w-6 h-6 animate-spin text-indigo-500 mr-2" />
            <span>Loading Shared Focus Session...</span>
          </div>
        ) : !session ? (
          <div className="bg-slate-900 border border-slate-800 rounded-2xl p-12 text-center text-gray-400">
            Shared session not found.
          </div>
        ) : (
          <div className="space-y-6">
            {/* Header Card */}
            <div className="bg-slate-900 border border-slate-800 rounded-2xl p-6 flex flex-col sm:flex-row sm:items-center justify-between gap-4 shadow-xl">
              <div className="space-y-1.5">
                <div className="flex items-center space-x-2">
                  <span className="text-[10px] font-extrabold uppercase tracking-wider px-2.5 py-0.5 rounded-full bg-indigo-950 text-indigo-300 border border-indigo-800">
                    Start Together
                  </span>
                  {session.subjectName && (
                    <span
                      className="text-xs font-bold px-2.5 py-0.5 rounded-full border"
                      style={{
                        backgroundColor: `${session.subjectColor || '#4F46E5'}20`,
                        borderColor: `${session.subjectColor || '#4F46E5'}60`,
                        color: session.subjectColor || '#A5B4FC',
                      }}
                    >
                      {session.subjectName}
                    </span>
                  )}
                </div>
                <h3 className="text-xl font-bold text-white tracking-tight">{session.title}</h3>
                {session.objective && (
                  <p className="text-xs text-gray-400 italic">Objective: {session.objective}</p>
                )}
              </div>

              <div className="flex items-center space-x-2 shrink-0">
                <span
                  className={`text-xs font-extrabold px-3 py-1.5 rounded-xl border ${
                    session.sessionState === 'ACTIVE'
                      ? 'bg-emerald-950 text-emerald-300 border-emerald-800 animate-pulse'
                      : session.sessionState === 'PAUSED'
                      ? 'bg-amber-950 text-amber-300 border-amber-800'
                      : session.sessionState === 'WAITING'
                      ? 'bg-indigo-950 text-indigo-300 border-indigo-800'
                      : 'bg-slate-800 text-gray-400 border-slate-700'
                  }`}
                >
                  ● {session.sessionState}
                </span>
              </div>
            </div>

            {/* Giant Countdown Clock */}
            <div className="bg-gradient-to-b from-slate-900 to-slate-950 border border-slate-800 rounded-3xl p-10 sm:p-14 text-center space-y-8 shadow-2xl relative overflow-hidden">
              <div className="space-y-3">
                <div className="text-6xl sm:text-8xl font-mono font-extrabold tracking-tight text-white drop-shadow-lg">
                  {formatTimer(secondsRemaining)}
                </div>
                <p className="text-xs text-gray-400 font-semibold tracking-wider uppercase">
                  {session.sessionState === 'WAITING'
                    ? 'Waiting for partner to accept invitation'
                    : session.sessionState === 'PAUSED'
                    ? 'Session Paused by Host'
                    : session.sessionState === 'COMPLETED'
                    ? 'Session Completed'
                    : session.sessionState === 'CANCELLED'
                    ? 'Session Cancelled'
                    : 'Synchronized Focus Timer'}
                </p>
              </div>

              {/* Progress Bar */}
              <div className="max-w-md mx-auto space-y-2">
                <div className="w-full bg-slate-800 h-2 rounded-full overflow-hidden">
                  <div
                    className="bg-gradient-to-r from-indigo-500 to-sky-400 h-full rounded-full transition-all duration-1000"
                    style={{ width: `${calculateProgress()}%` }}
                  />
                </div>
                <div className="flex justify-between text-[11px] font-mono text-gray-500">
                  <span>0:00</span>
                  <span>{formatTimer(session.plannedDurationSeconds)}</span>
                </div>
              </div>

              {/* Controls */}
              <div className="flex flex-wrap items-center justify-center gap-3 pt-2">
                {session.sessionState === 'WAITING' && (
                  <div className="text-xs text-gray-400 flex items-center space-x-2">
                    <Loader2 className="w-4 h-4 animate-spin text-indigo-400" />
                    <span>Invitation sent. Waiting for partner response...</span>
                  </div>
                )}

                {session.sessionState === 'ACTIVE' && isHost && (
                  <>
                    <button
                      onClick={handlePause}
                      disabled={actionLoading}
                      className="flex items-center space-x-2 bg-amber-600 hover:bg-amber-500 text-white font-bold text-xs px-6 py-3.5 rounded-xl transition-all shadow-lg shadow-amber-600/20 cursor-pointer disabled:opacity-50"
                    >
                      <Pause className="w-4 h-4" />
                      <span>Pause Session</span>
                    </button>
                    <button
                      onClick={handleFinish}
                      disabled={actionLoading}
                      className="flex items-center space-x-2 bg-emerald-600 hover:bg-emerald-500 text-white font-bold text-xs px-6 py-3.5 rounded-xl transition-all shadow-lg shadow-emerald-600/20 cursor-pointer disabled:opacity-50"
                    >
                      <CheckCircle2 className="w-4 h-4" />
                      <span>Finish & Save</span>
                    </button>
                  </>
                )}

                {session.sessionState === 'PAUSED' && isHost && (
                  <>
                    <button
                      onClick={handleResume}
                      disabled={actionLoading}
                      className="flex items-center space-x-2 bg-indigo-600 hover:bg-indigo-500 text-white font-bold text-xs px-6 py-3.5 rounded-xl transition-all shadow-lg shadow-indigo-600/20 cursor-pointer disabled:opacity-50"
                    >
                      <Play className="w-4 h-4" />
                      <span>Resume Session</span>
                    </button>
                    <button
                      onClick={handleFinish}
                      disabled={actionLoading}
                      className="flex items-center space-x-2 bg-emerald-600 hover:bg-emerald-500 text-white font-bold text-xs px-6 py-3.5 rounded-xl transition-all shadow-lg shadow-emerald-600/20 cursor-pointer disabled:opacity-50"
                    >
                      <CheckCircle2 className="w-4 h-4" />
                      <span>Finish & Save</span>
                    </button>
                  </>
                )}

                {!isHost && (session.sessionState === 'ACTIVE' || session.sessionState === 'PAUSED') && (
                  <button
                    onClick={handleLeave}
                    disabled={actionLoading}
                    className="flex items-center space-x-2 bg-slate-800 hover:bg-rose-950 hover:text-rose-300 text-gray-300 font-bold text-xs px-6 py-3.5 rounded-xl border border-slate-700 hover:border-rose-800 transition-all cursor-pointer disabled:opacity-50"
                  >
                    <LogOut className="w-4 h-4" />
                    <span>Leave Session</span>
                  </button>
                )}

                {(session.sessionState === 'COMPLETED' || session.sessionState === 'CANCELLED') && (
                  <Link
                    href="/dashboard"
                    className="flex items-center space-x-2 bg-indigo-600 hover:bg-indigo-500 text-white font-bold text-xs px-6 py-3 rounded-xl transition-all shadow-md shadow-indigo-600/20"
                  >
                    <span>Return to Dashboard</span>
                  </Link>
                )}
              </div>
            </div>

            {/* Participants Card */}
            <div className="space-y-3">
              <h4 className="text-sm font-bold text-white tracking-tight">Session Participants</h4>
              <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
                {session.participants.map((p) => {
                  const initials = `${p.firstName?.[0] || ''}${p.lastName?.[0] || ''}`.toUpperCase() || p.displayName[0].toUpperCase();
                  const isParticipantHost = p.userId === session.hostId;

                  return (
                    <div
                      key={p.userId}
                      className="bg-slate-900 border border-slate-800 rounded-2xl p-5 flex items-center justify-between gap-4"
                    >
                      <div className="flex items-center space-x-3.5 min-w-0">
                        <div className="w-11 h-11 rounded-xl bg-indigo-950 border border-indigo-800 flex items-center justify-center text-indigo-300 font-extrabold text-sm shrink-0">
                          {initials}
                        </div>
                        <div className="min-w-0 space-y-0.5">
                          <div className="flex items-center space-x-2">
                            <h5 className="text-sm font-bold text-white truncate">{p.displayName}</h5>
                            {isParticipantHost && (
                              <span className="text-[10px] font-bold px-1.5 py-0.2 rounded bg-indigo-900/80 text-indigo-300 border border-indigo-700">
                                Host
                              </span>
                            )}
                          </div>
                          <p className="text-xs text-gray-400">
                            {p.firstName} {p.lastName}
                          </p>
                        </div>
                      </div>

                      <div className="shrink-0">
                        <span
                          className={`text-xs font-bold px-2.5 py-1 rounded-xl border ${
                            p.status === 'JOINED'
                              ? 'bg-emerald-950 text-emerald-300 border-emerald-800'
                              : p.status === 'INVITED'
                              ? 'bg-amber-950 text-amber-300 border-amber-800'
                              : p.status === 'LEFT'
                              ? 'bg-slate-800 text-gray-400 border-slate-700'
                              : 'bg-rose-950 text-rose-300 border-rose-800'
                          }`}
                        >
                          {p.status}
                        </span>
                      </div>
                    </div>
                  );
                })}
              </div>
            </div>
          </div>
        )}
      </div>
    </AppLayout>
  );
}
