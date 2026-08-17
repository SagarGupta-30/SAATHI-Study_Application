'use client';

import React, { useState, useEffect, useCallback } from 'react';
import Link from 'next/link';
import { useRouter } from 'next/navigation';
import { useAuth } from '@/lib/auth/AuthContext';
import {
  TodayPlanResponse,
  DailyScheduleResponse,
  GoalResponse,
  getTodayPlan,
  rescheduleDailySchedule,
  updateGoalProgress,
  completeDailySchedule,
  skipDailySchedule,
  startDailySchedule
} from '@/lib/api/client';
import {
  Compass,
  Clock,
  Target,
  Calendar,
  CheckCircle2,
  Play,
  Pause,
  AlertCircle,
  TrendingUp,
  Sparkles,
  ArrowRight,
  RefreshCw,
  Edit3,
  X,
  ChevronRight,
  Flame,
  Check
} from 'lucide-react';

export default function PlanningPage() {
  const router = useRouter();
  const { user, isLoading: authLoading } = useAuth();

  const [plan, setPlan] = useState<TodayPlanResponse | null>(null);
  const [loading, setLoading] = useState<boolean>(true);
  const [error, setError] = useState<string | null>(null);

  // Reschedule Modal State
  const [reschedulingItem, setReschedulingItem] = useState<DailyScheduleResponse | null>(null);
  const [newStartTime, setNewStartTime] = useState<string>('');
  const [newEndTime, setNewEndTime] = useState<string>('');
  const [rescheduleError, setRescheduleError] = useState<string | null>(null);
  const [isRescheduling, setIsRescheduling] = useState<boolean>(false);

  const loadPlan = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const res = await getTodayPlan();
      if (res.data) {
        setPlan(res.data);
      }
    } catch (err: any) {
      setError(err.message || 'Failed to load daily plan');
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    if (!authLoading && !user) {
      router.push('/login');
      return;
    }
    if (user) {
      loadPlan();
    }
  }, [user, authLoading, router, loadPlan]);

  const handleStartSchedule = async (id: string) => {
    try {
      await startDailySchedule(id);
      loadPlan();
    } catch (err: any) {
      setError(err.message || 'Failed to start block');
    }
  };

  const handleCompleteSchedule = async (id: string) => {
    try {
      await completeDailySchedule(id);
      loadPlan();
    } catch (err: any) {
      setError(err.message || 'Failed to complete block');
    }
  };

  const handleSkipSchedule = async (id: string) => {
    try {
      await skipDailySchedule(id);
      loadPlan();
    } catch (err: any) {
      setError(err.message || 'Failed to skip block');
    }
  };

  const handleToggleGoalComplete = async (goal: GoalResponse) => {
    try {
      const nextProgress = goal.progress >= 100 ? 0 : 100;
      await updateGoalProgress(goal.id, nextProgress);
      loadPlan();
    } catch (err: any) {
      setError(err.message || 'Failed to update goal');
    }
  };

  const handleOpenReschedule = (item: DailyScheduleResponse) => {
    setReschedulingItem(item);
    setNewStartTime(item.startTime.substring(0, 5));
    setNewEndTime(item.endTime.substring(0, 5));
    setRescheduleError(null);
  };

  const handleConfirmReschedule = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!reschedulingItem) return;

    setIsRescheduling(true);
    setRescheduleError(null);
    try {
      await rescheduleDailySchedule(reschedulingItem.id, {
        startTime: `${newStartTime}:00`,
        endTime: `${newEndTime}:00`,
      });
      setReschedulingItem(null);
      loadPlan();
    } catch (err: any) {
      setRescheduleError(err.message || 'Failed to reschedule block');
    } finally {
      setIsRescheduling(false);
    }
  };

  const formatMinutes = (minutes: number) => {
    const hrs = Math.floor(minutes / 60);
    const mins = minutes % 60;
    if (hrs > 0 && mins > 0) return `${hrs}h ${mins}m`;
    if (hrs > 0) return `${hrs}h`;
    return `${mins}m`;
  };

  if (authLoading || loading) {
    return (
      <div className="flex items-center justify-center min-h-[60vh]">
        <div className="animate-spin rounded-full h-8 w-8 border-b-2 border-indigo-500" />
      </div>
    );
  }

  const next = plan?.nextActivity;

  return (
    <div className="max-w-5xl mx-auto space-y-6 pb-16">
      {/* Header Banner */}
      <div className="bg-slate-900 border border-slate-800 rounded-3xl p-6 sm:p-8 shadow-xl relative overflow-hidden">
        <div className="absolute top-0 right-0 w-80 h-80 bg-indigo-600/10 rounded-full blur-3xl pointer-events-none -mr-20 -mt-20" />

        <div className="relative z-10 flex flex-col md:flex-row md:items-center justify-between gap-4">
          <div className="space-y-1.5">
            <div className="inline-flex items-center space-x-2 px-3 py-1 bg-indigo-950/60 border border-indigo-800/60 rounded-full text-[11px] font-semibold text-indigo-400">
              <Compass className="w-3 h-3" />
              <span>Daily Planning Command Center</span>
            </div>
            <h1 className="text-2xl sm:text-3xl font-extrabold text-white tracking-tight">
              Today&apos;s Study Plan
            </h1>
            <p className="text-xs sm:text-sm text-gray-400 max-w-xl">
              Proactive study direction, live schedule tracking, and instant focus execution.
            </p>
          </div>

          <div className="flex items-center space-x-3">
            <button
              onClick={loadPlan}
              className="p-2.5 bg-slate-800 hover:bg-slate-700 border border-slate-700 text-white rounded-xl transition-all cursor-pointer"
              title="Refresh Plan"
            >
              <RefreshCw className="w-4 h-4 text-indigo-400" />
            </button>
            <Link
              href="/schedule/timetable"
              className="px-4 py-2.5 bg-indigo-600 hover:bg-indigo-500 text-white rounded-xl text-xs font-semibold shadow-md shadow-indigo-600/20 inline-flex items-center space-x-1.5"
            >
              <Calendar className="w-3.5 h-3.5" />
              <span>Weekly Timetable</span>
            </Link>
          </div>
        </div>
      </div>

      {error && (
        <div className="p-4 bg-rose-950/40 border border-rose-800 text-rose-300 rounded-2xl text-xs">
          {error}
        </div>
      )}

      {/* WHAT'S NEXT CARD */}
      {next && (
        <div className="bg-gradient-to-r from-indigo-950/80 via-slate-900 to-slate-900 border-2 border-indigo-500/40 rounded-3xl p-6 sm:p-8 shadow-2xl relative overflow-hidden">
          <div className="flex flex-col sm:flex-row items-start sm:items-center justify-between gap-6">
            <div className="space-y-2 flex-1 min-w-0">
              <div className="flex items-center space-x-2">
                <span className="text-[10px] font-extrabold uppercase tracking-wider px-2.5 py-0.5 rounded-full bg-indigo-500 text-white shadow-sm">
                  {next.type === 'CURRENT_STUDY' ? 'IN PROGRESS' : 'NEXT UP'}
                </span>
                <span className="text-xs font-semibold text-indigo-300">•</span>
                <span className="text-xs font-semibold text-indigo-300">{next.reason}</span>
              </div>

              <h2 className="text-xl sm:text-2xl font-black text-white truncate tracking-tight">
                {next.title}
              </h2>

              <div className="flex items-center space-x-3 text-xs text-gray-400 flex-wrap gap-y-1 font-medium">
                {next.startTime && next.endTime && (
                  <span className="font-mono bg-slate-800/80 border border-slate-700/60 px-2 py-0.5 rounded-lg text-gray-300">
                    {next.startTime.substring(0, 5)} – {next.endTime.substring(0, 5)}
                  </span>
                )}
                {next.durationMinutes > 0 && (
                  <span>{next.durationMinutes} minutes duration</span>
                )}
                {next.subjectName && (
                  <span
                    className="px-2 py-0.5 rounded-lg border font-bold text-[11px]"
                    style={{
                      backgroundColor: `${next.subjectColor || '#4F46E5'}20`,
                      borderColor: `${next.subjectColor || '#4F46E5'}60`,
                      color: next.subjectColor || '#A5B4FC',
                    }}
                  >
                    {next.subjectName}
                  </span>
                )}
              </div>
            </div>

            {/* Action Button */}
            <div className="shrink-0 self-end sm:self-center">
              {next.actionType === 'START_FOCUS' && (
                <Link
                  href="/focus"
                  className="px-6 py-3.5 bg-indigo-600 hover:bg-indigo-500 text-white font-extrabold text-xs sm:text-sm rounded-2xl transition-all shadow-xl shadow-indigo-600/30 flex items-center space-x-2 cursor-pointer group"
                >
                  <Play className="w-4 h-4 fill-current group-hover:scale-110 transition-transform" />
                  <span>Start Focus Session</span>
                </Link>
              )}
              {next.actionType === 'OPEN_FOCUS' && (
                <Link
                  href="/focus"
                  className="px-6 py-3.5 bg-emerald-600 hover:bg-emerald-500 text-white font-extrabold text-xs sm:text-sm rounded-2xl transition-all shadow-xl shadow-emerald-600/30 flex items-center space-x-2 cursor-pointer"
                >
                  <Play className="w-4 h-4 fill-current animate-pulse" />
                  <span>Open Active Timer</span>
                </Link>
              )}
              {next.actionType === 'OPEN_GOALS' && (
                <Link
                  href="/goals"
                  className="px-6 py-3.5 bg-purple-600 hover:bg-purple-500 text-white font-extrabold text-xs sm:text-sm rounded-2xl transition-all shadow-xl shadow-purple-600/30 flex items-center space-x-2 cursor-pointer"
                >
                  <Target className="w-4 h-4" />
                  <span>Review Goals</span>
                </Link>
              )}
              {next.actionType === 'PLAN_SCHEDULE' && (
                <Link
                  href="/schedule"
                  className="px-6 py-3.5 bg-indigo-600 hover:bg-indigo-500 text-white font-extrabold text-xs sm:text-sm rounded-2xl transition-all shadow-xl shadow-indigo-600/30 flex items-center space-x-2 cursor-pointer"
                >
                  <Calendar className="w-4 h-4" />
                  <span>Plan Schedule</span>
                </Link>
              )}
            </div>
          </div>
        </div>
      )}

      {/* STUDY PROGRESS & STATS OVERVIEW */}
      <div className="grid grid-cols-1 md:grid-cols-3 gap-4">
        {/* Planned vs Completed */}
        <div className="bg-slate-900 border border-slate-800 rounded-3xl p-6 space-y-3">
          <div className="flex items-center justify-between text-xs font-semibold text-gray-400">
            <span>Study Progress</span>
            <span className="font-bold text-white">
              {formatMinutes(plan?.completedStudyMinutes || 0)} / {formatMinutes(plan?.plannedStudyMinutes || 0)}
            </span>
          </div>

          <div className="w-full h-2.5 bg-slate-800 rounded-full overflow-hidden">
            <div
              className="h-full bg-gradient-to-r from-indigo-500 to-sky-400 rounded-full transition-all duration-500"
              style={{
                width: `${
                  plan?.plannedStudyMinutes
                    ? Math.min(100, Math.round(((plan.completedStudyMinutes || 0) / plan.plannedStudyMinutes) * 100))
                    : 0
                }%`,
              }}
            />
          </div>

          <p className="text-[11px] text-gray-500">
            {plan?.remainingPlannedStudyMinutes
              ? `${formatMinutes(plan.remainingPlannedStudyMinutes)} remaining planned study`
              : 'All planned study completed!'}
          </p>
        </div>

        {/* Adherence Rate */}
        <div className="bg-slate-900 border border-slate-800 rounded-3xl p-6 space-y-2 flex flex-col justify-between">
          <div className="flex items-center justify-between text-xs font-semibold text-gray-400">
            <span>Schedule Adherence</span>
            <TrendingUp className="w-4 h-4 text-emerald-400" />
          </div>
          <div className="text-2xl font-black text-white">
            {plan?.adherencePercentage || 0}%
          </div>
          <p className="text-[11px] text-gray-500">
            Compliance against scheduled routine blocks
          </p>
        </div>

        {/* Goals Progress */}
        <div className="bg-slate-900 border border-slate-800 rounded-3xl p-6 space-y-2 flex flex-col justify-between">
          <div className="flex items-center justify-between text-xs font-semibold text-gray-400">
            <span>Today&apos;s Goals</span>
            <Target className="w-4 h-4 text-purple-400" />
          </div>
          <div className="text-2xl font-black text-white">
            {plan?.todayGoals.filter((g) => g.status === 'COMPLETED').length || 0} / {plan?.todayGoals.length || 0}
          </div>
          <p className="text-[11px] text-gray-500">
            Milestones checked off today
          </p>
        </div>
      </div>

      {/* TODAY'S SCHEDULE BLOCKS */}
      <div className="bg-slate-900 border border-slate-800 rounded-3xl p-6 sm:p-8 space-y-6 shadow-xl">
        <div className="flex items-center justify-between">
          <div className="flex items-center space-x-2">
            <Calendar className="w-5 h-5 text-indigo-400" />
            <h3 className="text-lg font-bold text-white tracking-tight">Today&apos;s Schedule</h3>
          </div>
          <Link
            href="/schedule"
            className="text-xs font-semibold text-indigo-400 hover:text-indigo-300 flex items-center space-x-1"
          >
            <span>Full Schedule Page</span>
            <ArrowRight className="w-3.5 h-3.5" />
          </Link>
        </div>

        {!plan?.upcomingStudyBlocks || plan.upcomingStudyBlocks.length === 0 ? (
          <div className="p-8 text-center bg-slate-950/40 border border-slate-800/80 rounded-2xl space-y-2">
            <p className="text-xs text-gray-400 font-medium">No study blocks planned for today</p>
            <Link
              href="/schedule"
              className="text-xs font-bold text-indigo-400 hover:text-indigo-300 inline-block"
            >
              + Add a study block
            </Link>
          </div>
        ) : (
          <div className="space-y-3">
            {plan.upcomingStudyBlocks.map((item) => (
              <div
                key={item.id}
                className="bg-slate-950/40 border border-slate-800 hover:border-slate-700 rounded-2xl p-4 sm:p-5 flex flex-col sm:flex-row sm:items-center justify-between gap-4 transition-all"
              >
                <div className="flex items-start sm:items-center space-x-4 min-w-0 flex-1">
                  <div className="font-mono text-xs font-semibold text-gray-400 shrink-0 w-28">
                    {item.startTime.substring(0, 5)} – {item.endTime.substring(0, 5)}
                  </div>
                  <div className="min-w-0 space-y-1">
                    <div className="flex items-center space-x-2 flex-wrap gap-y-1">
                      <h4 className="text-sm font-bold text-white truncate">{item.title}</h4>
                      {item.subject && (
                        <span
                          className="text-[10px] font-bold px-2 py-0.2 rounded-md border"
                          style={{
                            backgroundColor: `${item.subject.colorCode || '#4F46E5'}20`,
                            borderColor: `${item.subject.colorCode || '#4F46E5'}60`,
                            color: item.subject.colorCode || '#A5B4FC',
                          }}
                        >
                          {item.subject.name}
                        </span>
                      )}
                    </div>
                  </div>
                </div>

                <div className="flex items-center space-x-2 self-end sm:self-center shrink-0">
                  <span
                    className={`text-[10px] font-bold px-2.5 py-1 rounded-lg border ${
                      item.status === 'COMPLETED'
                        ? 'bg-emerald-950 text-emerald-300 border-emerald-800'
                        : item.status === 'IN_PROGRESS'
                        ? 'bg-indigo-950 text-indigo-300 border-indigo-800 animate-pulse'
                        : item.status === 'SKIPPED'
                        ? 'bg-rose-950 text-rose-300 border-rose-800'
                        : 'bg-slate-800 text-gray-400 border-slate-700'
                    }`}
                  >
                    {item.status}
                  </span>

                  {item.status === 'PLANNED' && (
                    <>
                      <button
                        onClick={() => handleStartSchedule(item.id)}
                        className="px-2.5 py-1 bg-indigo-600 hover:bg-indigo-500 text-white rounded-lg text-xs font-semibold cursor-pointer"
                        title="Start Block"
                      >
                        Start
                      </button>
                      <button
                        onClick={() => handleOpenReschedule(item)}
                        className="p-1.5 text-gray-400 hover:text-white hover:bg-slate-800 rounded-lg cursor-pointer"
                        title="Reschedule Block"
                      >
                        <Edit3 className="w-3.5 h-3.5" />
                      </button>
                      <button
                        onClick={() => handleSkipSchedule(item.id)}
                        className="px-2.5 py-1 bg-slate-800 hover:bg-slate-700 text-gray-300 rounded-lg text-xs font-semibold cursor-pointer"
                        title="Skip Block"
                      >
                        Skip
                      </button>
                    </>
                  )}

                  {item.status === 'IN_PROGRESS' && (
                    <button
                      onClick={() => handleCompleteSchedule(item.id)}
                      className="px-3 py-1 bg-emerald-600 hover:bg-emerald-500 text-white rounded-lg text-xs font-semibold cursor-pointer"
                    >
                      Complete
                    </button>
                  )}
                </div>
              </div>
            ))}
          </div>
        )}
      </div>

      {/* TODAY'S GOALS CHECKLIST */}
      <div className="bg-slate-900 border border-slate-800 rounded-3xl p-6 sm:p-8 space-y-6 shadow-xl">
        <div className="flex items-center justify-between">
          <div className="flex items-center space-x-2">
            <Target className="w-5 h-5 text-purple-400" />
            <h3 className="text-lg font-bold text-white tracking-tight">Today&apos;s Goal Checklist</h3>
          </div>
          <Link
            href="/goals"
            className="text-xs font-semibold text-indigo-400 hover:text-indigo-300 flex items-center space-x-1"
          >
            <span>All Goals</span>
            <ArrowRight className="w-3.5 h-3.5" />
          </Link>
        </div>

        {!plan?.todayGoals || plan.todayGoals.length === 0 ? (
          <div className="p-8 text-center bg-slate-950/40 border border-slate-800/80 rounded-2xl space-y-2">
            <p className="text-xs text-gray-400 font-medium">No target goals due today</p>
            <Link href="/goals" className="text-xs font-bold text-indigo-400 hover:text-indigo-300 inline-block">
              + Create a new goal
            </Link>
          </div>
        ) : (
          <div className="space-y-3">
            {plan.todayGoals.map((goal) => (
              <div
                key={goal.id}
                className={`bg-slate-950/40 border rounded-2xl p-4 sm:p-5 flex items-center justify-between gap-4 transition-all ${
                  goal.status === 'COMPLETED'
                    ? 'border-emerald-900/40 opacity-75'
                    : 'border-slate-800 hover:border-slate-700'
                }`}
              >
                <div className="flex items-center space-x-3.5 min-w-0 flex-1">
                  <button
                    onClick={() => handleToggleGoalComplete(goal)}
                    className={`w-6 h-6 rounded-full border flex items-center justify-center transition-colors cursor-pointer shrink-0 ${
                      goal.status === 'COMPLETED'
                        ? 'bg-emerald-600 border-emerald-500 text-white'
                        : 'border-slate-600 hover:border-indigo-400 bg-slate-800'
                    }`}
                  >
                    {goal.status === 'COMPLETED' && <Check className="w-3.5 h-3.5" />}
                  </button>

                  <div className="min-w-0 space-y-0.5">
                    <h4
                      className={`text-sm font-semibold truncate ${
                        goal.status === 'COMPLETED' ? 'line-through text-gray-500' : 'text-white'
                      }`}
                    >
                      {goal.title}
                    </h4>
                    {goal.subject && (
                      <p className="text-[11px] text-gray-500 font-medium">{goal.subject.name}</p>
                    )}
                  </div>
                </div>

                <div className="flex items-center space-x-3 shrink-0">
                  <span
                    className={`text-[10px] font-bold px-2 py-0.5 rounded-full border ${
                      goal.priority === 'HIGH'
                        ? 'text-rose-300 bg-rose-950 border-rose-800'
                        : goal.priority === 'LOW'
                        ? 'text-gray-400 bg-slate-800 border-slate-700'
                        : 'text-amber-300 bg-amber-950 border-amber-800'
                    }`}
                  >
                    {goal.priority}
                  </span>
                </div>
              </div>
            ))}
          </div>
        )}
      </div>

      {/* INLINE RESCHEDULE MODAL */}
      {reschedulingItem && (
        <div className="fixed inset-0 z-50 bg-black/70 backdrop-blur-sm flex items-center justify-center p-4">
          <div className="bg-slate-900 border border-slate-800 rounded-3xl p-6 sm:p-8 max-w-md w-full space-y-6 shadow-2xl animate-in zoom-in-95">
            <div className="flex items-center justify-between">
              <div className="space-y-0.5">
                <span className="text-[10px] font-extrabold uppercase tracking-wider text-indigo-400">
                  Reschedule Daily Block
                </span>
                <h3 className="text-base font-bold text-white truncate">{reschedulingItem.title}</h3>
              </div>
              <button
                onClick={() => setReschedulingItem(null)}
                className="p-1.5 rounded-lg text-gray-400 hover:text-white hover:bg-slate-800"
              >
                <X className="w-5 h-5" />
              </button>
            </div>

            <p className="text-xs text-gray-400 leading-relaxed">
              Adjust the time slot for today only. Your recurring weekly timetable will remain unchanged.
            </p>

            {rescheduleError && (
              <div className="p-3 bg-rose-950/40 border border-rose-800 text-rose-300 rounded-xl text-xs">
                {rescheduleError}
              </div>
            )}

            <form onSubmit={handleConfirmReschedule} className="space-y-4">
              <div className="grid grid-cols-2 gap-4">
                <div className="space-y-1.5">
                  <label className="text-xs font-semibold text-gray-300">Start Time</label>
                  <input
                    type="time"
                    required
                    value={newStartTime}
                    onChange={(e) => setNewStartTime(e.target.value)}
                    className="w-full bg-slate-950 border border-slate-800 rounded-xl px-3 py-2 text-white text-xs font-mono focus:outline-none focus:border-indigo-500"
                  />
                </div>
                <div className="space-y-1.5">
                  <label className="text-xs font-semibold text-gray-300">End Time</label>
                  <input
                    type="time"
                    required
                    value={newEndTime}
                    onChange={(e) => setNewEndTime(e.target.value)}
                    className="w-full bg-slate-950 border border-slate-800 rounded-xl px-3 py-2 text-white text-xs font-mono focus:outline-none focus:border-indigo-500"
                  />
                </div>
              </div>

              <div className="flex items-center justify-end space-x-3 pt-2">
                <button
                  type="button"
                  onClick={() => setReschedulingItem(null)}
                  className="px-4 py-2 bg-slate-800 hover:bg-slate-700 text-gray-300 rounded-xl text-xs font-semibold cursor-pointer"
                >
                  Cancel
                </button>
                <button
                  type="submit"
                  disabled={isRescheduling}
                  className="px-5 py-2 bg-indigo-600 hover:bg-indigo-500 disabled:opacity-50 text-white rounded-xl text-xs font-semibold cursor-pointer shadow-md shadow-indigo-600/20"
                >
                  {isRescheduling ? 'Rescheduling...' : 'Save New Time'}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
}
