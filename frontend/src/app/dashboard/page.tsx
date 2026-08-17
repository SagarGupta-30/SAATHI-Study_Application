'use client';

import React, { useState, useEffect } from 'react';
import Link from 'next/link';
import { AppLayout } from '@/components/layout/AppLayout';
import { useAuth } from '@/lib/auth/AuthContext';
import {
  getTodayFocusSummary,
  getTodayGoals,
  getDailySchedule,
  getPartners,
  getRecentActivities,
  getTodayPlan,
  TodayFocusSummaryResponse,
  TodayGoalsSummaryResponse,
  DailyScheduleResponse,
  DailyScheduleSummaryResponse,
  PartnerSummaryResponse,
  GoalResponse,
  ActivityEventDto,
  TodayPlanResponse
} from '@/lib/api/client';
import {
  Clock,
  Calendar,
  Target,
  Users,
  BarChart3,
  BookMarked,
  ArrowRight,
  Sparkles,
  Play,
  Pause,
  CheckCircle2,
  AlertCircle,
  TrendingUp,
  UserPlus,
  Activity,
  Bell,
  Compass
} from 'lucide-react';

export default function DashboardPage() {
  const { user } = useAuth();
  const [focusSummary, setFocusSummary] = useState<TodayFocusSummaryResponse | null>(null);
  const [goalSummary, setGoalSummary] = useState<TodayGoalsSummaryResponse | null>(null);
  const [dailySchedules, setDailySchedules] = useState<DailyScheduleResponse[]>([]);
  const [dailySummary, setDailySummary] = useState<DailyScheduleSummaryResponse | null>(null);
  const [partners, setPartners] = useState<PartnerSummaryResponse[]>([]);
  const [recentActivities, setRecentActivities] = useState<ActivityEventDto[]>([]);
  const [todayPlan, setTodayPlan] = useState<TodayPlanResponse | null>(null);

  useEffect(() => {
    getTodayFocusSummary().then((r) => setFocusSummary(r.data)).catch(() => {});
    getTodayGoals().then((r) => setGoalSummary(r.data)).catch(() => {});
    getPartners().then((r) => setPartners(r.data || [])).catch(() => {});
    getRecentActivities(5).then((r) => setRecentActivities(r.data || [])).catch(() => {});
    getTodayPlan().then((r) => setTodayPlan(r.data || null)).catch(() => {});
    getDailySchedule().then((r) => {
      setDailySchedules(r.data?.schedules || []);
      setDailySummary(r.data?.summary || null);
    }).catch(() => {});
  }, []);

  const getGreeting = () => {
    const hour = new Date().getHours();
    if (hour < 12) return 'Good morning';
    if (hour < 18) return 'Good afternoon';
    return 'Good evening';
  };

  const formatFocusDuration = (seconds: number) => {
    if (!seconds || seconds <= 0) return '0h 0m';
    const hours = Math.floor(seconds / 3600);
    const mins = Math.floor((seconds % 3600) / 60);
    return `${hours}h ${mins}m`;
  };

  const formatMinutes = (minutes: number) => {
    const hrs = Math.floor(minutes / 60);
    const mins = minutes % 60;
    if (hrs > 0 && mins > 0) return `${hrs}h ${mins}m`;
    if (hrs > 0) return `${hrs}h`;
    return `${mins}m`;
  };

  const activeSession = focusSummary?.activeSession;

  const overviewMetrics = [
    {
      label: 'Today Study Time',
      value: formatFocusDuration(focusSummary?.todayFocusSeconds || 0),
      subtext: focusSummary?.todayFocusSeconds ? 'Calculated from completed focus blocks' : 'No focus recorded today',
      icon: Clock,
      live: true,
    },
    {
      label: 'Planned Study Time',
      value: dailySummary ? formatMinutes(dailySummary.plannedStudyDurationMinutes) : '0m',
      subtext: dailySummary ? `${dailySummary.totalStudyBlocks} study block${dailySummary.totalStudyBlocks !== 1 ? 's' : ''} scheduled` : 'No study blocks today',
      icon: Calendar,
      live: !!dailySummary,
    },
    {
      label: 'Schedule Adherence',
      value: dailySummary && dailySummary.plannedStudyDurationMinutes > 0 ? `${dailySummary.adherencePercentage}%` : '—',
      subtext: dailySummary && dailySummary.plannedStudyDurationMinutes > 0 ? 'Completed vs planned study time' : 'No planned study time today',
      icon: TrendingUp,
      live: !!dailySummary && (dailySummary?.plannedStudyDurationMinutes || 0) > 0,
    },
    {
      label: 'Active Goals',
      value: goalSummary ? goalSummary.activeGoalCount.toString() : '—',
      subtext: 'Goals in TODO or IN_PROGRESS',
      icon: Target,
      live: !!goalSummary,
    },
  ];

  const featureCards = [
    {
      title: 'Focus Sessions',
      description: 'Start focused study blocks with custom Pomodoro timers.',
      href: '/focus',
      icon: Clock,
      status: 'functional',
      actionText: 'Start Focus Session',
      badge: 'Functional',
    },
    {
      title: 'Daily Schedule & Timetable',
      description: 'Structure your weekly routines and track planned vs actual study time.',
      href: '/schedule',
      icon: Calendar,
      status: 'functional',
      actionText: 'Manage Schedule',
      badge: 'Functional',
    },
    {
      title: 'Goals & Planning',
      description: 'Define daily, weekly, and personal learning goals.',
      href: '/goals',
      icon: Target,
      status: 'functional',
      actionText: 'Manage Goals',
      badge: 'Functional',
    },
    {
      title: 'Subjects & Curriculum',
      description: "Organize subjects, course codes, and categories you're learning.",
      href: '/subjects',
      icon: BookMarked,
      status: 'functional',
      actionText: 'Manage Subjects',
      badge: 'Functional',
    },
    {
      title: 'Study Partner',
      description: 'Connect with study partners for accountability and schedule sharing.',
      href: '/partner',
      icon: Users,
      status: 'functional',
      actionText: 'Connect & View',
      badge: 'Functional',
    },
    {
      title: 'Study Analytics & Insights',
      description: 'Analyze weekly focus trends, subject breakdowns, and evidence-based insights.',
      href: '/analytics',
      icon: BarChart3,
      status: 'functional',
      actionText: 'View Insights',
      badge: 'Functional',
    },
  ];

  return (
    <AppLayout>
      {/* Welcome Banner */}
      <section className="bg-gradient-to-r from-indigo-950/80 via-slate-900 to-slate-900 border border-slate-800 rounded-2xl p-8 shadow-lg relative overflow-hidden">
        <div className="relative z-10 space-y-4">
          <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4">
            <div className="space-y-1">
              <div className="inline-flex items-center space-x-2 px-3 py-1 rounded-full bg-indigo-900/50 border border-indigo-700/60 text-xs font-semibold text-indigo-300">
                <Sparkles className="w-3.5 h-3.5 text-indigo-400" />
                <span>Saathi Productivity Engine Active</span>
              </div>
              <h2 className="text-2xl sm:text-3xl font-extrabold text-white tracking-tight">
                {getGreeting()}, {user?.displayName || user?.firstName}!
              </h2>
            </div>
            <Link
              href="/focus"
              className="bg-indigo-600 hover:bg-indigo-500 text-white font-bold text-xs px-5 py-3 rounded-xl transition-all flex items-center space-x-2 shadow-lg shadow-indigo-600/30 w-fit"
            >
              <Play className="w-4 h-4 fill-current" />
              <span>Start Focus Session</span>
            </Link>
          </div>
          <p className="text-sm text-gray-300 max-w-2xl leading-relaxed">
            Welcome to your Saathi workspace. Plan your timetable, execute focused sessions, and track your schedule adherence.
          </p>
        </div>
      </section>

      {/* What's Next Command Card */}
      {todayPlan?.nextActivity && (
        <section className="bg-gradient-to-r from-indigo-950/90 via-slate-900 to-slate-900 border-2 border-indigo-500/40 rounded-2xl p-6 shadow-xl relative overflow-hidden">
          <div className="flex flex-col sm:flex-row items-start sm:items-center justify-between gap-4">
            <div className="space-y-1.5 min-w-0 flex-1">
              <div className="flex items-center space-x-2">
                <span className="text-[10px] font-extrabold uppercase tracking-wider px-2 py-0.5 rounded-full bg-indigo-600 text-white">
                  {todayPlan.nextActivity.type === 'CURRENT_STUDY' ? 'IN PROGRESS' : 'NEXT UP'}
                </span>
                <span className="text-xs text-gray-400">•</span>
                <span className="text-xs font-semibold text-indigo-300">{todayPlan.nextActivity.reason}</span>
              </div>
              <h3 className="text-lg sm:text-xl font-bold text-white tracking-tight truncate">
                {todayPlan.nextActivity.title}
              </h3>
              <div className="flex items-center space-x-3 text-xs text-gray-400 font-medium">
                {todayPlan.nextActivity.startTime && todayPlan.nextActivity.endTime && (
                  <span className="font-mono bg-slate-800 px-2 py-0.5 rounded text-gray-300">
                    {todayPlan.nextActivity.startTime.substring(0, 5)} – {todayPlan.nextActivity.endTime.substring(0, 5)}
                  </span>
                )}
                {todayPlan.nextActivity.durationMinutes > 0 && (
                  <span>{todayPlan.nextActivity.durationMinutes} mins</span>
                )}
                {todayPlan.nextActivity.subjectName && (
                  <span
                    className="px-2 py-0.5 rounded font-bold text-[10px]"
                    style={{
                      backgroundColor: `${todayPlan.nextActivity.subjectColor || '#4F46E5'}20`,
                      color: todayPlan.nextActivity.subjectColor || '#A5B4FC',
                    }}
                  >
                    {todayPlan.nextActivity.subjectName}
                  </span>
                )}
              </div>
            </div>

            <div className="shrink-0 flex items-center space-x-2 self-end sm:self-center">
              <Link
                href="/planning"
                className="px-3.5 py-2 bg-slate-800 hover:bg-slate-700 text-gray-300 text-xs font-semibold rounded-xl transition-colors inline-flex items-center space-x-1"
              >
                <Compass className="w-3.5 h-3.5 text-indigo-400" />
                <span>Daily Plan</span>
              </Link>
              {todayPlan.nextActivity.actionType === 'START_FOCUS' && (
                <Link
                  href="/focus"
                  className="px-4 py-2 bg-indigo-600 hover:bg-indigo-500 text-white text-xs font-bold rounded-xl transition-all shadow-md shadow-indigo-600/30 flex items-center space-x-1.5"
                >
                  <Play className="w-3.5 h-3.5 fill-current" />
                  <span>Start Focus</span>
                </Link>
              )}
              {todayPlan.nextActivity.actionType === 'OPEN_FOCUS' && (
                <Link
                  href="/focus"
                  className="px-4 py-2 bg-emerald-600 hover:bg-emerald-500 text-white text-xs font-bold rounded-xl transition-all shadow-md shadow-emerald-600/30 flex items-center space-x-1.5"
                >
                  <Play className="w-3.5 h-3.5 fill-current animate-pulse" />
                  <span>Open Timer</span>
                </Link>
              )}
              {todayPlan.nextActivity.actionType === 'OPEN_GOALS' && (
                <Link
                  href="/goals"
                  className="px-4 py-2 bg-purple-600 hover:bg-purple-500 text-white text-xs font-bold rounded-xl transition-all shadow-md shadow-purple-600/30 flex items-center space-x-1.5"
                >
                  <Target className="w-3.5 h-3.5" />
                  <span>View Goals</span>
                </Link>
              )}
            </div>
          </div>
        </section>
      )}

      {/* Active Session Banner */}
      {activeSession && (
        <section className="bg-indigo-950/70 border border-indigo-800/80 rounded-2xl p-6 flex flex-col sm:flex-row items-center justify-between gap-4 shadow-xl">
          <div className="flex items-center space-x-4">
            <div className="w-12 h-12 rounded-xl bg-indigo-900 border border-indigo-700 flex items-center justify-center text-indigo-300 shrink-0">
              {activeSession.status === 'RUNNING' ? (
                <Play className="w-6 h-6 fill-current animate-pulse text-emerald-400" />
              ) : (
                <Pause className="w-6 h-6 text-amber-400" />
              )}
            </div>
            <div className="space-y-0.5">
              <div className="flex items-center space-x-2">
                <span className="text-xs font-bold uppercase tracking-wider text-indigo-300">
                  Active Session ({activeSession.status})
                </span>
                <span className="text-xs text-gray-400">•</span>
                <span className="text-xs font-bold text-white">{activeSession.subject?.name}</span>
              </div>
              <p className="text-xs text-gray-300">
                {activeSession.objective ? `"${activeSession.objective}"` : 'Focus in progress...'}
              </p>
            </div>
          </div>
          <Link
            href="/focus"
            className="bg-indigo-600 hover:bg-indigo-500 text-white text-xs font-bold px-5 py-2.5 rounded-lg transition-colors cursor-pointer shrink-0"
          >
            Open Timer
          </Link>
        </section>
      )}

      {/* Today's Metrics */}
      <section className="space-y-4">
        <h3 className="text-lg font-bold text-white tracking-tight">Today&apos;s Overview</h3>
        <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
          {overviewMetrics.map((metric) => {
            const Icon = metric.icon;
            return (
              <div key={metric.label} className="bg-slate-900 border border-slate-800 rounded-xl p-5 space-y-3">
                <div className="flex items-center justify-between">
                  <span className="text-xs font-medium text-gray-400">{metric.label}</span>
                  <Icon className={`w-4 h-4 ${metric.live ? 'text-indigo-400' : 'text-gray-600'}`} />
                </div>
                <div className={`text-2xl font-bold tracking-tight ${metric.live ? 'text-white' : 'text-gray-500'}`}>
                  {metric.value}
                </div>
                <p className="text-[11px] text-gray-500">{metric.subtext}</p>
              </div>
            );
          })}
        </div>
      </section>

      {/* Today's Schedule Section */}
      {dailySchedules.length > 0 && (
        <section className="space-y-4">
          <div className="flex items-center justify-between">
            <h3 className="text-lg font-bold text-white tracking-tight">Today&apos;s Schedule</h3>
            <div className="flex items-center space-x-3">
              <span className="text-xs text-gray-400">
                <strong className="text-white">{dailySummary?.completedStudyBlocks || 0}</strong> of{' '}
                {dailySummary?.totalStudyBlocks || 0} study blocks completed
              </span>
              <Link
                href="/schedule"
                className="text-xs font-semibold text-indigo-400 hover:text-indigo-300 flex items-center space-x-1"
              >
                <span>Full Schedule</span>
                <ArrowRight className="w-3 h-3" />
              </Link>
            </div>
          </div>

          <div className="bg-slate-900 border border-slate-800 rounded-2xl overflow-hidden divide-y divide-slate-800/80">
            {dailySchedules.slice(0, 5).map((item) => (
              <div
                key={item.id}
                className="flex items-center justify-between px-5 py-4 hover:bg-slate-800/40 transition-colors"
              >
                <div className="flex items-center space-x-3 min-w-0 flex-1">
                  <div
                    className={`w-6 h-6 rounded-full flex items-center justify-center shrink-0 border ${
                      item.status === 'COMPLETED'
                        ? 'bg-emerald-950 border-emerald-800 text-emerald-400'
                        : item.status === 'IN_PROGRESS'
                        ? 'bg-indigo-950 border-indigo-800 text-indigo-400'
                        : 'bg-slate-800 border-slate-700 text-gray-500'
                    }`}
                  >
                    {item.status === 'COMPLETED' ? (
                      <CheckCircle2 className="w-3.5 h-3.5" />
                    ) : item.status === 'IN_PROGRESS' ? (
                      <Play className="w-3 h-3 fill-current" />
                    ) : (
                      <Clock className="w-3 h-3" />
                    )}
                  </div>
                  <div className="min-w-0">
                    <h4 className="text-sm font-semibold text-white truncate">{item.title}</h4>
                    <div className="flex items-center space-x-2 text-[11px] text-gray-500">
                      <span className="font-mono">
                        {item.startTime.substring(0, 5)} – {item.endTime.substring(0, 5)}
                      </span>
                      {item.subject && (
                        <>
                          <span>•</span>
                          <span>{item.subject.name}</span>
                        </>
                      )}
                    </div>
                  </div>
                </div>

                <div className="flex items-center space-x-3 shrink-0 ml-4">
                  <span
                    className={`text-[10px] font-bold px-2 py-0.5 rounded-full border ${
                      item.activityType === 'STUDY'
                        ? 'bg-indigo-950 text-indigo-300 border-indigo-800'
                        : item.activityType === 'CLASS'
                        ? 'bg-purple-950 text-purple-300 border-purple-800'
                        : 'bg-slate-800 text-gray-300 border-slate-700'
                    }`}
                  >
                    {item.activityType}
                  </span>
                  <span
                    className={`text-[10px] font-bold px-2 py-0.5 rounded-full border ${
                      item.status === 'COMPLETED'
                        ? 'bg-emerald-950 text-emerald-300 border-emerald-800'
                        : item.status === 'IN_PROGRESS'
                        ? 'bg-indigo-950 text-indigo-300 border-indigo-800'
                        : 'bg-slate-800 text-gray-400 border-slate-700'
                    }`}
                  >
                    {item.status}
                  </span>
                </div>
              </div>
            ))}
          </div>
        </section>
      )}

      {/* Study Partner Accountability Section */}
      <section className="space-y-4">
        <div className="flex items-center justify-between">
          <div className="flex items-center space-x-2">
            <Users className="w-5 h-5 text-indigo-400" />
            <h3 className="text-lg font-bold text-white tracking-tight">Study Partner Accountability</h3>
          </div>
          <Link href="/partner" className="text-xs font-semibold text-indigo-400 hover:text-indigo-300 flex items-center space-x-1">
            <span>Manage partners</span>
            <ArrowRight className="w-3 h-3" />
          </Link>
        </div>

        {partners.length === 0 ? (
          <div className="bg-slate-900 border border-slate-800 rounded-2xl p-6 flex flex-col sm:flex-row sm:items-center justify-between gap-4">
            <div className="space-y-1">
              <h4 className="text-sm font-bold text-white">Find a Study Partner</h4>
              <p className="text-xs text-gray-400 max-w-md">
                Connect with classmates, friends, or exam partners to share study schedules and stay mutually accountable.
              </p>
            </div>
            <Link
              href="/partner"
              className="inline-flex items-center space-x-2 bg-indigo-600 hover:bg-indigo-500 text-white font-bold text-xs px-4 py-2.5 rounded-xl transition-all shadow-md shadow-indigo-600/20 w-fit shrink-0"
            >
              <UserPlus className="w-3.5 h-3.5" />
              <span>Find Partners</span>
            </Link>
          </div>
        ) : (
          <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-4">
            {partners.slice(0, 3).map((p) => {
              const initials = `${p.firstName?.[0] || ''}${p.lastName?.[0] || ''}`.toUpperCase() || p.displayName[0].toUpperCase();
              return (
                <div
                  key={p.userId}
                  className="bg-slate-900 border border-slate-800 rounded-2xl p-5 flex items-center justify-between gap-4 hover:border-slate-700 transition-all"
                >
                  <div className="flex items-center space-x-3 min-w-0">
                    <div className="w-10 h-10 rounded-xl bg-indigo-950 border border-indigo-800 flex items-center justify-center text-indigo-300 font-extrabold text-xs shrink-0">
                      {initials}
                    </div>
                    <div className="min-w-0">
                      <h4 className="text-sm font-bold text-white truncate">{p.displayName}</h4>
                      <p className="text-xs text-gray-400 truncate">
                        {p.institution || `${p.firstName} ${p.lastName}`}
                      </p>
                    </div>
                  </div>
                  <Link
                    href={`/partner/${p.userId}`}
                    className="text-xs font-bold text-indigo-400 hover:text-indigo-300 flex items-center space-x-1 shrink-0"
                  >
                    <span>View</span>
                    <ArrowRight className="w-3 h-3" />
                  </Link>
                </div>
              );
            })}
          </div>
        )}
      </section>

      {/* Today's Goals Section */}
      {goalSummary && goalSummary.totalCount > 0 && (
        <section className="space-y-4">
          <div className="flex items-center justify-between">
            <h3 className="text-lg font-bold text-white tracking-tight">Today&apos;s Goals</h3>
            <div className="flex items-center space-x-3">
              <span className="text-xs text-gray-400">
                <strong className="text-white">{goalSummary.completedCount}</strong> / {goalSummary.totalCount} completed
              </span>
              <Link href="/goals" className="text-xs font-semibold text-indigo-400 hover:text-indigo-300 flex items-center space-x-1">
                <span>View all</span>
                <ArrowRight className="w-3 h-3" />
              </Link>
            </div>
          </div>

          <div className="bg-slate-900 border border-slate-800 rounded-2xl overflow-hidden divide-y divide-slate-800/80">
            {goalSummary.goals.slice(0, 5).map((goal: GoalResponse) => (
              <div
                key={goal.id}
                className="flex items-center justify-between px-5 py-4 hover:bg-slate-800/40 transition-colors"
              >
                <div className="flex items-center space-x-3 min-w-0 flex-1">
                  <div
                    className={`w-6 h-6 rounded-full flex items-center justify-center shrink-0 border ${
                      goal.status === 'COMPLETED'
                        ? 'bg-emerald-950 border-emerald-800'
                        : goal.status === 'IN_PROGRESS'
                        ? 'bg-indigo-950 border-indigo-800'
                        : 'bg-slate-800 border-slate-700'
                    }`}
                  >
                    {goal.status === 'COMPLETED' ? (
                      <CheckCircle2 className="w-3.5 h-3.5 text-emerald-400" />
                    ) : goal.status === 'IN_PROGRESS' ? (
                      <Play className="w-3 h-3 text-indigo-400" />
                    ) : (
                      <div className="w-2 h-2 rounded-full bg-gray-600" />
                    )}
                  </div>
                  <div className="min-w-0">
                    <Link
                      href={`/goals/${goal.id}`}
                      className="text-sm font-semibold text-white hover:text-indigo-300 transition-colors block truncate"
                    >
                      {goal.title}
                    </Link>
                    {goal.subject && (
                      <p className="text-[11px] text-gray-500">{goal.subject.name}</p>
                    )}
                  </div>
                </div>
                <div className="flex items-center space-x-3 shrink-0 ml-4">
                  <div className="hidden sm:flex items-center space-x-2">
                    <div className="w-16 h-1.5 bg-slate-800 rounded-full overflow-hidden">
                      <div
                        className={`h-full rounded-full ${goal.progress >= 100 ? 'bg-emerald-500' : 'bg-indigo-500'}`}
                        style={{ width: `${goal.progress}%` }}
                      />
                    </div>
                    <span className={`text-[11px] font-bold w-8 text-right ${goal.progress >= 100 ? 'text-emerald-400' : 'text-gray-400'}`}>
                      {goal.progress}%
                    </span>
                  </div>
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
        </section>
      )}

      {/* Recent Activity Feed */}
      {recentActivities.length > 0 && (
        <section className="space-y-4">
          <div className="flex items-center justify-between">
            <div className="flex items-center space-x-2">
              <Activity className="w-5 h-5 text-sky-400" />
              <h3 className="text-lg font-bold text-white tracking-tight">Recent Activity</h3>
            </div>
            <Link
              href="/activity"
              className="text-xs font-semibold text-indigo-400 hover:text-indigo-300 flex items-center space-x-1"
            >
              <span>View full timeline</span>
              <ArrowRight className="w-3 h-3" />
            </Link>
          </div>

          <div className="bg-slate-900 border border-slate-800 rounded-2xl overflow-hidden divide-y divide-slate-800/80">
            {recentActivities.map((act) => (
              <div
                key={act.id}
                className="flex items-center justify-between px-5 py-3.5 hover:bg-slate-800/40 transition-colors"
              >
                <div className="flex items-center space-x-3 min-w-0 flex-1">
                  <div className="w-2 h-2 rounded-full bg-indigo-400 shrink-0" />
                  <p className="text-xs font-medium text-gray-200 truncate">{act.description}</p>
                </div>
                <span className="text-[10px] text-gray-500 font-mono shrink-0 ml-4">
                  {new Date(act.createdAt).toLocaleDateString(undefined, {
                    month: 'short',
                    day: 'numeric',
                    hour: '2-digit',
                    minute: '2-digit',
                  })}
                </span>
              </div>
            ))}
          </div>
        </section>
      )}

      {/* Feature Cards */}
      <section className="space-y-4">
        <h3 className="text-lg font-bold text-white tracking-tight">Productivity Modules</h3>
        <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-6">
          {featureCards.map((card) => {
            const Icon = card.icon;
            const isFunctional = card.status === 'functional';
            return (
              <div
                key={card.title}
                className={`bg-slate-900 border rounded-xl p-6 flex flex-col justify-between transition-all duration-200 ${
                  isFunctional
                    ? 'border-indigo-500/40 hover:border-indigo-500 shadow-md hover:shadow-indigo-500/10'
                    : 'border-slate-800 opacity-80'
                }`}
              >
                <div className="space-y-4">
                  <div className="flex items-center justify-between">
                    <div
                      className={`w-10 h-10 rounded-lg flex items-center justify-center ${
                        isFunctional
                          ? 'bg-indigo-950 text-indigo-400 border border-indigo-800/60'
                          : 'bg-slate-800 text-gray-500'
                      }`}
                    >
                      <Icon className="w-5 h-5" />
                    </div>
                    <span
                      className={`text-[10px] font-bold px-2 py-0.5 rounded-full border ${
                        isFunctional
                          ? 'bg-emerald-950 text-emerald-300 border-emerald-800/60'
                          : 'bg-slate-800 text-gray-400 border-slate-700'
                      }`}
                    >
                      {card.badge}
                    </span>
                  </div>
                  <div className="space-y-1">
                    <h4 className="text-base font-semibold text-white">{card.title}</h4>
                    <p className="text-xs text-gray-400 leading-relaxed">{card.description}</p>
                  </div>
                </div>
                <div className="pt-6">
                  {isFunctional ? (
                    <Link
                      href={card.href}
                      className="inline-flex items-center space-x-2 text-xs font-bold text-indigo-400 hover:text-indigo-300 group"
                    >
                      <span>{card.actionText}</span>
                      <ArrowRight className="w-4 h-4 group-hover:translate-x-1 transition-transform" />
                    </Link>
                  ) : (
                    <span className="text-xs font-semibold text-gray-500 cursor-not-allowed">{card.actionText}</span>
                  )}
                </div>
              </div>
            );
          })}
        </div>
      </section>
    </AppLayout>
  );
}
