'use client';

import React, { useState, useEffect, useRef, useCallback } from 'react';
import Link from 'next/link';
import { AppLayout } from '@/components/layout/AppLayout';
import {
  getSubjects,
  getActiveStudySession,
  startStudySession,
  pauseStudySession,
  resumeStudySession,
  completeStudySession,
  cancelStudySession,
  getActiveGoals,
  getDailySchedule,
  SubjectDto,
  GoalResponse,
  DailyScheduleResponse,
  StudySessionResponse,
  SessionType,
  SessionStatus
} from '@/lib/api/client';
import {
  Play,
  Pause,
  CheckCircle2,
  XCircle,
  Clock,
  History,
  AlertCircle,
  Loader2,
  RotateCcw,
  Sparkles,
  BookMarked
} from 'lucide-react';

export default function FocusPage() {
  const [subjects, setSubjects] = useState<SubjectDto[]>([]);
  const [selectedSubjectId, setSelectedSubjectId] = useState<string>('');
  const [sessionType, setSessionType] = useState<SessionType>('POMODORO');
  const [plannedMinutes, setPlannedMinutes] = useState<number>(25);
  const [customMinutes, setCustomMinutes] = useState<number>(30);
  const [objective, setObjective] = useState<string>('');

  // Optional goal linkage
  const [activeGoals, setActiveGoals] = useState<GoalResponse[]>([]);
  const [selectedGoalId, setSelectedGoalId] = useState<string>('');

  // Optional scheduled activity linkage
  const [todaySchedules, setTodaySchedules] = useState<DailyScheduleResponse[]>([]);
  const [selectedScheduleId, setSelectedScheduleId] = useState<string>('');

  // Active Session State
  const [activeSession, setActiveSession] = useState<StudySessionResponse | null>(null);
  const [elapsedSeconds, setElapsedSeconds] = useState<number>(0);
  const [completedSession, setCompletedSession] = useState<StudySessionResponse | null>(null);

  // Status & Error
  const [isLoading, setIsLoading] = useState<boolean>(true);
  const [isActionLoading, setIsActionLoading] = useState<boolean>(false);
  const [error, setError] = useState<string | null>(null);

  const timerRef = useRef<NodeJS.Timeout | null>(null);

  const totalPlannedSeconds = sessionType === 'CUSTOM' ? customMinutes * 60 : plannedMinutes * 60;

  // Load Subjects and Recover Active Session
  const initFocusState = useCallback(async () => {
    setIsLoading(true);
    setError(null);
    try {
      const [subjectsRes, activeRes] = await Promise.all([
        getSubjects(),
        getActiveStudySession(),
      ]);

      const subList = subjectsRes.data || [];
      setSubjects(subList);
      if (subList.length > 0) {
        setSelectedSubjectId(subList[0].id);
      }

      // Load active goals for optional goal selector
      getActiveGoals().then(r => setActiveGoals(r.data || [])).catch(() => {});

      // Load today's schedules for optional scheduled activity selector
      getDailySchedule().then(r => {
        const scheds = (r.data?.schedules || []).filter(
          s => (s.activityType === 'STUDY' || s.activityType === 'CLASS' || s.activityType === 'ASSIGNMENT') &&
               (s.status === 'PLANNED' || s.status === 'IN_PROGRESS')
        );
        setTodaySchedules(scheds);
      }).catch(() => {});

      if (activeRes.data) {
        const session = activeRes.data;
        setActiveSession(session);
        setSessionType(session.sessionType);
        setSelectedSubjectId(session.subject?.id || (subList[0]?.id || ''));
        if (session.objective) setObjective(session.objective);

        // Compute elapsed time from server data
        const elapsed = session.currentElapsedSeconds || 0;
        setElapsedSeconds(elapsed);

      }
    } catch (err: unknown) {
      if (err instanceof Error) {
        setError(err.message);
      } else {
        setError('Failed to initialize focus state');
      }
    } finally {
      setIsLoading(false);
    }
  }, []);

  useEffect(() => {
    initFocusState();
  }, [initFocusState]);

  // Live Timer Tick Loop
  useEffect(() => {
    if (activeSession && activeSession.status === 'RUNNING') {
      timerRef.current = setInterval(() => {
        setElapsedSeconds((prev) => prev + 1);
      }, 1000);
    } else {
      if (timerRef.current) clearInterval(timerRef.current);
    }

    return () => {
      if (timerRef.current) clearInterval(timerRef.current);
    };
  }, [activeSession]);

  const handleStartSession = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!selectedSubjectId) {
      setError('Please select a subject to focus on');
      return;
    }

    setIsActionLoading(true);
    setError(null);
    setCompletedSession(null);

    const plannedSecs = sessionType === 'CUSTOM' ? customMinutes * 60 : plannedMinutes * 60;

    try {
      const res = await startStudySession({
        subjectId: selectedSubjectId,
        sessionType,
        plannedDurationSeconds: plannedSecs,
        objective: objective.trim() || undefined,
        goalId: selectedGoalId || undefined,
        dailyScheduleId: selectedScheduleId || undefined,
      });

      setActiveSession(res.data);
      setElapsedSeconds(0);
    } catch (err: unknown) {
      if (err instanceof Error) {
        setError(err.message);
      } else {
        setError('Failed to start focus session');
      }
    } finally {
      setIsActionLoading(false);
    }
  };

  const handlePause = async () => {
    if (!activeSession) return;
    setIsActionLoading(true);
    setError(null);
    try {
      const res = await pauseStudySession(activeSession.id);
      setActiveSession(res.data);
      if (res.data.currentElapsedSeconds !== undefined) {
        setElapsedSeconds(res.data.currentElapsedSeconds);
      }
    } catch (err: unknown) {
      if (err instanceof Error) setError(err.message);
    } finally {
      setIsActionLoading(false);
    }
  };

  const handleResume = async () => {
    if (!activeSession) return;
    setIsActionLoading(true);
    setError(null);
    try {
      const res = await resumeStudySession(activeSession.id);
      setActiveSession(res.data);
    } catch (err: unknown) {
      if (err instanceof Error) setError(err.message);
    } finally {
      setIsActionLoading(false);
    }
  };

  const handleComplete = async () => {
    if (!activeSession) return;
    setIsActionLoading(true);
    setError(null);
    try {
      const res = await completeStudySession(activeSession.id);
      setCompletedSession(res.data);
      setActiveSession(null);
      setElapsedSeconds(0);
    } catch (err: unknown) {
      if (err instanceof Error) setError(err.message);
    } finally {
      setIsActionLoading(false);
    }
  };

  const handleCancel = async () => {
    if (!activeSession) return;
    if (!window.confirm('Are you sure you want to cancel this focus session? Recorded time will not count towards completion.')) {
      return;
    }
    setIsActionLoading(true);
    setError(null);
    try {
      await cancelStudySession(activeSession.id);
      setActiveSession(null);
      setElapsedSeconds(0);
    } catch (err: unknown) {
      if (err instanceof Error) setError(err.message);
    } finally {
      setIsActionLoading(false);
    }
  };

  // Format Helper: MM:SS or HH:MM:SS
  const formatTimeDisplay = (totalSecs: number) => {
    const hours = Math.floor(totalSecs / 3600);
    const mins = Math.floor((totalSecs % 3600) / 60);
    const secs = totalSecs % 60;

    const pad = (n: number) => n.toString().padStart(2, '0');
    if (hours > 0) {
      return `${pad(hours)}:${pad(mins)}:${pad(secs)}`;
    }
    return `${pad(mins)}:${pad(secs)}`;
  };

  // Timer Calculation
  const isRunning = activeSession?.status === 'RUNNING';
  const isPaused = activeSession?.status === 'PAUSED';
  const currentPlanned = activeSession ? activeSession.plannedDurationSeconds : totalPlannedSeconds;
  const remainingSeconds = Math.max(0, currentPlanned - elapsedSeconds);
  const progressPercent = Math.min(100, (elapsedSeconds / currentPlanned) * 100);

  if (isLoading) {
    return (
      <AppLayout>
        <div className="min-h-[400px] flex items-center justify-center text-gray-400 text-sm">
          <div className="flex items-center space-x-2">
            <Loader2 className="w-5 h-5 animate-spin text-indigo-500" />
            <span>Loading Focus Environment...</span>
          </div>
        </div>
      </AppLayout>
    );
  }

  return (
    <AppLayout>
      <div className="max-w-4xl mx-auto space-y-8">
        {/* Top Header */}
        <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4">
          <div className="space-y-1">
            <h2 className="text-2xl font-bold text-white tracking-tight">Focus Workspace</h2>
            <p className="text-xs text-gray-400">Deep work blocks & Pomodoro study sessions</p>
          </div>

          <Link
            href="/focus/history"
            className="inline-flex items-center space-x-2 bg-slate-800 hover:bg-slate-700 text-gray-200 text-xs font-semibold px-4 py-2.5 rounded-lg border border-slate-700 transition-colors w-fit"
          >
            <History className="w-4 h-4 text-indigo-400" />
            <span>Session History</span>
          </Link>
        </div>

        {error && (
          <div className="bg-rose-950/60 border border-rose-800/60 rounded-xl p-4 flex items-start space-x-3 text-xs text-rose-300">
            <AlertCircle className="w-4 h-4 text-rose-400 shrink-0 mt-0.5" />
            <span>{error}</span>
          </div>
        )}

        {/* Subjects Warning if user has no subjects */}
        {subjects.length === 0 && !activeSession && !completedSession && (
          <div className="bg-amber-950/40 border border-amber-800/50 rounded-2xl p-6 text-center space-y-3">
            <BookMarked className="w-8 h-8 text-amber-400 mx-auto" />
            <h3 className="text-sm font-bold text-amber-200">No Subjects Available</h3>
            <p className="text-xs text-gray-400 max-w-md mx-auto">
              You need at least one subject before starting a study session. Add custom subjects to organize your learning material.
            </p>
            <Link
              href="/subjects"
              className="inline-flex items-center space-x-2 bg-amber-600 hover:bg-amber-500 text-white text-xs font-semibold px-4 py-2 rounded-lg transition-colors"
            >
              <span>Add Custom Subject</span>
            </Link>
          </div>
        )}

        {/* COMPLETED SESSION SUMMARY CARD */}
        {completedSession && (
          <div className="bg-emerald-950/60 border border-emerald-800/80 rounded-2xl p-8 text-center space-y-4 shadow-xl animate-fade-in">
            <div className="w-14 h-14 rounded-2xl bg-emerald-900/80 border border-emerald-700/80 flex items-center justify-center text-emerald-300 mx-auto">
              <CheckCircle2 className="w-8 h-8" />
            </div>
            <div className="space-y-1">
              <h3 className="text-2xl font-extrabold text-white">Focus Session Complete!</h3>
              <p className="text-sm font-semibold text-emerald-300">
                You focused for {Math.floor(completedSession.actualDurationSeconds / 60)} minutes on {completedSession.subject?.name}
              </p>
              {completedSession.objective && (
                <p className="text-xs text-gray-300 italic pt-1">&quot;{completedSession.objective}&quot;</p>
              )}
            </div>
            <button
              onClick={() => setCompletedSession(null)}
              className="inline-flex items-center space-x-2 bg-emerald-600 hover:bg-emerald-500 text-white text-xs font-bold px-6 py-3 rounded-xl transition-all cursor-pointer"
            >
              <RotateCcw className="w-4 h-4" />
              <span>Start Another Session</span>
            </button>
          </div>
        )}

        {/* MAIN TIMER DISPLAY CARD */}
        <div className="bg-slate-900 border border-slate-800 rounded-3xl p-8 sm:p-12 shadow-2xl flex flex-col items-center justify-center space-y-8 relative overflow-hidden">
          {/* Active Session Status Badge */}
          {activeSession && (
            <div className="absolute top-6 left-6 flex items-center space-x-2">
              <span className={`w-2.5 h-2.5 rounded-full ${isRunning ? 'bg-emerald-400 animate-ping' : 'bg-amber-400'}`} />
              <span className="text-xs font-bold tracking-wider text-gray-300 uppercase">
                {activeSession.status}
              </span>
            </div>
          )}

          {/* Active Subject Tag */}
          {activeSession && (
            <div className="flex items-center space-x-2 bg-slate-950/80 border border-slate-800 px-4 py-1.5 rounded-full text-xs font-semibold text-white">
              <span
                className="w-3 h-3 rounded-full border border-white/20"
                style={{ backgroundColor: activeSession.subject?.colorCode || '#4F46E5' }}
              />
              <span>{activeSession.subject?.name}</span>
            </div>
          )}

          {/* CIRCULAR SVG TIMER DISPLAY */}
          <div className="relative w-64 h-64 sm:w-72 sm:h-72 flex items-center justify-center">
            <svg className="w-full h-full transform -rotate-90" viewBox="0 0 100 100">
              {/* Background Ring */}
              <circle
                cx="50"
                cy="50"
                r="44"
                stroke="currentColor"
                strokeWidth="6"
                className="text-slate-800 fill-none"
              />
              {/* Animated Progress Ring */}
              <circle
                cx="50"
                cy="50"
                r="44"
                stroke="currentColor"
                strokeWidth="6"
                strokeDasharray="276.46"
                strokeDashoffset={276.46 - (276.46 * progressPercent) / 100}
                strokeLinecap="round"
                className={`fill-none transition-all duration-1000 ${
                  isPaused ? 'text-amber-400' : 'text-indigo-500'
                }`}
              />
            </svg>

            {/* Central Digital Readout */}
            <div className="absolute inset-0 flex flex-col items-center justify-center space-y-1">
              <span className="text-4xl sm:text-5xl font-mono font-extrabold text-white tracking-tight">
                {formatTimeDisplay(remainingSeconds)}
              </span>
              <span className="text-[11px] font-semibold text-gray-400 tracking-widest uppercase">
                {activeSession ? 'Remaining' : 'Planned'}
              </span>
            </div>
          </div>

          {/* Active Objective Summary */}
          {activeSession?.objective && (
            <div className="text-center max-w-md bg-slate-950/60 border border-slate-800 px-4 py-2.5 rounded-xl text-xs text-indigo-300">
              <span className="text-gray-400 font-medium">Objective: </span>
              <span>{activeSession.objective}</span>
            </div>
          )}

          {/* ACTIVE SESSION CONTROL BUTTONS */}
          {activeSession ? (
            <div className="flex items-center space-x-4 pt-2">
              {isRunning && (
                <button
                  onClick={handlePause}
                  disabled={isActionLoading}
                  className="bg-amber-600 hover:bg-amber-500 text-white font-bold text-xs px-6 py-3 rounded-xl transition-all flex items-center space-x-2 cursor-pointer shadow-lg shadow-amber-600/20"
                >
                  {isActionLoading ? <Loader2 className="w-4 h-4 animate-spin" /> : <Pause className="w-4 h-4" />}
                  <span>Pause</span>
                </button>
              )}

              {isPaused && (
                <button
                  onClick={handleResume}
                  disabled={isActionLoading}
                  className="bg-indigo-600 hover:bg-indigo-500 text-white font-bold text-xs px-6 py-3 rounded-xl transition-all flex items-center space-x-2 cursor-pointer shadow-lg shadow-indigo-600/20"
                >
                  {isActionLoading ? <Loader2 className="w-4 h-4 animate-spin" /> : <Play className="w-4 h-4" />}
                  <span>Resume</span>
                </button>
              )}

              <button
                onClick={handleComplete}
                disabled={isActionLoading}
                className="bg-emerald-600 hover:bg-emerald-500 text-white font-bold text-xs px-6 py-3 rounded-xl transition-all flex items-center space-x-2 cursor-pointer shadow-lg shadow-emerald-600/20"
              >
                {isActionLoading ? <Loader2 className="w-4 h-4 animate-spin" /> : <CheckCircle2 className="w-4 h-4" />}
                <span>Finish</span>
              </button>

              <button
                onClick={handleCancel}
                disabled={isActionLoading}
                className="bg-slate-800 hover:bg-rose-950/60 border border-slate-700 hover:border-rose-800 text-gray-300 hover:text-rose-300 font-semibold text-xs px-4 py-3 rounded-xl transition-all flex items-center space-x-2 cursor-pointer"
              >
                <XCircle className="w-4 h-4" />
                <span>Cancel</span>
              </button>
            </div>
          ) : (
            /* SESSION CONFIGURATION FORM (Idle State) */
            <form onSubmit={handleStartSession} className="w-full max-w-md space-y-6">
              {/* Subject Dropdown */}
              <div className="space-y-1.5">
                <label className="text-xs font-medium text-gray-300">Target Subject</label>
                <select
                  disabled={subjects.length === 0}
                  value={selectedSubjectId}
                  onChange={(e) => setSelectedSubjectId(e.target.value)}
                  className="w-full bg-slate-950/80 border border-slate-800 rounded-xl px-4 py-3 text-sm text-white focus:outline-none focus:border-indigo-500 transition-colors"
                >
                  {subjects.map((sub) => (
                    <option key={sub.id} value={sub.id}>
                      {sub.name} {sub.code ? `(${sub.code})` : ''}
                    </option>
                  ))}
                </select>
              </div>

              {/* Session Type Selector */}
              <div className="space-y-1.5">
                <label className="text-xs font-medium text-gray-300">Session Mode</label>
                <div className="grid grid-cols-3 gap-2">
                  {(['POMODORO', 'CUSTOM', 'DEEP_FOCUS'] as SessionType[]).map((type) => (
                    <button
                      key={type}
                      type="button"
                      onClick={() => setSessionType(type)}
                      className={`py-2.5 rounded-xl text-xs font-semibold border transition-all cursor-pointer ${
                        sessionType === type
                          ? 'bg-indigo-600 text-white border-indigo-500 shadow-md shadow-indigo-600/20'
                          : 'bg-slate-950/60 text-gray-400 border-slate-800 hover:text-white'
                      }`}
                    >
                      {type === 'POMODORO' ? 'Pomodoro' : type === 'CUSTOM' ? 'Custom' : 'Deep Focus'}
                    </button>
                  ))}
                </div>
              </div>

              {/* Duration Presets / Custom Slider */}
              <div className="space-y-2">
                <label className="text-xs font-medium text-gray-300">Planned Duration</label>

                {sessionType === 'POMODORO' && (
                  <div className="grid grid-cols-2 gap-3">
                    <button
                      type="button"
                      onClick={() => setPlannedMinutes(25)}
                      className={`py-2.5 rounded-xl text-xs font-semibold border transition-all cursor-pointer ${
                        plannedMinutes === 25
                          ? 'bg-indigo-950 text-indigo-300 border-indigo-700'
                          : 'bg-slate-950/60 text-gray-400 border-slate-800'
                      }`}
                    >
                      25 Minutes
                    </button>
                    <button
                      type="button"
                      onClick={() => setPlannedMinutes(50)}
                      className={`py-2.5 rounded-xl text-xs font-semibold border transition-all cursor-pointer ${
                        plannedMinutes === 50
                          ? 'bg-indigo-950 text-indigo-300 border-indigo-700'
                          : 'bg-slate-950/60 text-gray-400 border-slate-800'
                      }`}
                    >
                      50 Minutes
                    </button>
                  </div>
                )}

                {sessionType === 'DEEP_FOCUS' && (
                  <div className="grid grid-cols-2 gap-3">
                    <button
                      type="button"
                      onClick={() => setPlannedMinutes(90)}
                      className={`py-2.5 rounded-xl text-xs font-semibold border transition-all cursor-pointer ${
                        plannedMinutes === 90
                          ? 'bg-indigo-950 text-indigo-300 border-indigo-700'
                          : 'bg-slate-950/60 text-gray-400 border-slate-800'
                      }`}
                    >
                      90 Minutes
                    </button>
                    <button
                      type="button"
                      onClick={() => setPlannedMinutes(120)}
                      className={`py-2.5 rounded-xl text-xs font-semibold border transition-all cursor-pointer ${
                        plannedMinutes === 120
                          ? 'bg-indigo-950 text-indigo-300 border-indigo-700'
                          : 'bg-slate-950/60 text-gray-400 border-slate-800'
                      }`}
                    >
                      120 Minutes
                    </button>
                  </div>
                )}

                {sessionType === 'CUSTOM' && (
                  <div className="space-y-2 bg-slate-950/80 p-4 rounded-xl border border-slate-800">
                    <div className="flex items-center justify-between text-xs text-gray-300">
                      <span>Custom Duration:</span>
                      <span className="font-bold text-indigo-400">{customMinutes} minutes</span>
                    </div>
                    <input
                      type="range"
                      min="5"
                      max="240"
                      step="5"
                      value={customMinutes}
                      onChange={(e) => setCustomMinutes(Number(e.target.value))}
                      className="w-full accent-indigo-500"
                    />
                  </div>
                )}
              </div>

              {/* Objective Input */}
              <div className="space-y-1.5">
                <label className="text-xs font-medium text-gray-300">Session Objective (Optional)</label>
                <input
                  type="text"
                  value={objective}
                  onChange={(e) => setObjective(e.target.value)}
                  placeholder="e.g. Complete Chapter 4 exercises"
                  className="w-full bg-slate-950/80 border border-slate-800 rounded-xl px-4 py-3 text-sm text-white focus:outline-none focus:border-indigo-500 transition-colors"
                />
              </div>

              {/* Optional Goal Link */}
              {activeGoals.length > 0 && (
                <div className="space-y-1.5">
                  <label className="text-xs font-medium text-gray-300">Link to Goal <span className="text-gray-600">(optional)</span></label>
                  <select
                    value={selectedGoalId}
                    onChange={e => setSelectedGoalId(e.target.value)}
                    className="w-full bg-slate-950/80 border border-slate-800 rounded-xl px-4 py-3 text-sm text-white focus:outline-none focus:border-indigo-500 transition-colors"
                  >
                    <option value="">None — just focus</option>
                    {activeGoals.map(g => (
                      <option key={g.id} value={g.id}>[{g.goalType}] {g.title}</option>
                    ))}
                  </select>
                </div>
              )}

              {/* Optional Scheduled Activity Link */}
              {todaySchedules.length > 0 && (
                <div className="space-y-1.5">
                  <label className="text-xs font-medium text-gray-300">Link to Scheduled Activity <span className="text-gray-600">(optional)</span></label>
                  <select
                    value={selectedScheduleId}
                    onChange={e => {
                      const val = e.target.value;
                      setSelectedScheduleId(val);
                      if (val) {
                        const sched = todaySchedules.find(s => s.id === val);
                        if (sched?.subject?.id) setSelectedSubjectId(sched.subject.id);
                        if (sched?.title && !objective) setObjective(sched.title);
                      }
                    }}
                    className="w-full bg-slate-950/80 border border-slate-800 rounded-xl px-4 py-3 text-sm text-white focus:outline-none focus:border-indigo-500 transition-colors"
                  >
                    <option value="">None — standalone session</option>
                    {todaySchedules.map(s => (
                      <option key={s.id} value={s.id}>
                        [{s.startTime.substring(0, 5)} - {s.endTime.substring(0, 5)}] {s.title}
                      </option>
                    ))}
                  </select>
                </div>
              )}

              {/* Submit Start Focus */}
              <button
                type="submit"
                disabled={isActionLoading || subjects.length === 0}
                className="w-full bg-indigo-600 hover:bg-indigo-500 disabled:opacity-50 text-white font-bold text-sm py-3.5 rounded-xl transition-all shadow-lg shadow-indigo-600/30 flex items-center justify-center space-x-2 cursor-pointer"
              >
                {isActionLoading ? (
                  <Loader2 className="w-5 h-5 animate-spin" />
                ) : (
                  <>
                    <Play className="w-5 h-5 fill-current" />
                    <span>Start Focus Session</span>
                  </>
                )}
              </button>
            </form>
          )}
        </div>
      </div>
    </AppLayout>
  );
}
