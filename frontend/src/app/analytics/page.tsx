'use client';

import React, { useState, useEffect, useCallback } from 'react';
import Link from 'next/link';
import { AppLayout } from '@/components/layout/AppLayout';
import {
  AnalyticsOverviewResponse,
  StudyTrendResponse,
  SubjectAnalyticsResponse,
  GoalAnalyticsResponse,
  ScheduleAnalyticsResponse,
  StreakResponse,
  InsightResponse,
  getAnalyticsOverview,
  getStudyTrend,
  getSubjectAnalytics,
  getGoalAnalytics,
  getScheduleAnalytics,
  getStudyStreak,
  getInsights
} from '@/lib/api/client';
import {
  TrendingUp,
  Clock,
  Flame,
  CheckCircle2,
  Calendar,
  Sparkles,
  BookOpen,
  ArrowUpRight,
  ArrowDownRight,
  AlertCircle,
  Loader2,
  Target,
  BarChart3,
  Award,
  ChevronRight,
  Layers
} from 'lucide-react';

export default function AnalyticsDashboardPage() {
  const [range, setRange] = useState<string>('7D');
  const [overview, setOverview] = useState<AnalyticsOverviewResponse | null>(null);
  const [trend, setTrend] = useState<StudyTrendResponse | null>(null);
  const [subjects, setSubjects] = useState<SubjectAnalyticsResponse | null>(null);
  const [goals, setGoals] = useState<GoalAnalyticsResponse | null>(null);
  const [schedule, setSchedule] = useState<ScheduleAnalyticsResponse | null>(null);
  const [streak, setStreak] = useState<StreakResponse | null>(null);
  const [insights, setInsights] = useState<InsightResponse | null>(null);

  const [isLoading, setIsLoading] = useState<boolean>(true);
  const [error, setError] = useState<string | null>(null);

  const loadAnalytics = useCallback(async () => {
    setIsLoading(true);
    setError(null);
    try {
      const [oRes, tRes, sRes, gRes, scRes, stRes, iRes] = await Promise.all([
        getAnalyticsOverview(range),
        getStudyTrend(range),
        getSubjectAnalytics(range === 'TODAY' ? '7D' : range),
        getGoalAnalytics(range === 'TODAY' ? '7D' : range),
        getScheduleAnalytics(range),
        getStudyStreak(),
        getInsights(range),
      ]);
      setOverview(oRes.data);
      setTrend(tRes.data);
      setSubjects(sRes.data);
      setGoals(gRes.data);
      setSchedule(scRes.data);
      setStreak(stRes.data);
      setInsights(iRes.data);
    } catch (err: unknown) {
      setError(err instanceof Error ? err.message : 'Failed to load analytics data');
    } finally {
      setIsLoading(false);
    }
  }, [range]);

  useEffect(() => {
    loadAnalytics();
  }, [loadAnalytics]);

  const formatHoursMins = (totalSeconds?: number) => {
    if (!totalSeconds || totalSeconds <= 0) return '0m';
    const hrs = Math.floor(totalSeconds / 3600);
    const mins = Math.floor((totalSeconds % 3600) / 60);
    if (hrs > 0 && mins > 0) return `${hrs}h ${mins}m`;
    if (hrs > 0) return `${hrs}h`;
    return `${mins}m`;
  };

  const getMaxTrendSeconds = () => {
    if (!trend || trend.dailyPoints.length === 0) return 3600;
    const max = Math.max(...trend.dailyPoints.map((p) => p.studySeconds));
    return max > 0 ? max : 3600;
  };

  return (
    <AppLayout>
      <div className="space-y-8 max-w-6xl mx-auto">
        {/* Header with Range Filter */}
        <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4">
          <div className="space-y-1">
            <h2 className="text-2xl font-bold text-white tracking-tight flex items-center space-x-2.5">
              <TrendingUp className="w-6 h-6 text-indigo-400" />
              <span>Study Insights</span>
            </h2>
            <p className="text-xs text-gray-400">
              Understand your study habits. Improve your consistency.
            </p>
          </div>

          {/* Time Range Selector */}
          <div className="flex items-center space-x-1.5 bg-slate-900 border border-slate-800 rounded-xl p-1 shrink-0 w-fit">
            {[
              { label: 'Today', value: 'TODAY' },
              { label: '7 Days', value: '7D' },
              { label: '30 Days', value: '30D' },
              { label: '90 Days', value: '90D' },
            ].map((tab) => (
              <button
                key={tab.value}
                onClick={() => setRange(tab.value)}
                className={`text-xs font-bold px-3.5 py-1.5 rounded-lg transition-all cursor-pointer ${
                  range === tab.value
                    ? 'bg-indigo-600 text-white shadow-sm'
                    : 'text-gray-400 hover:text-white'
                }`}
              >
                {tab.label}
              </button>
            ))}
          </div>
        </div>

        {error && (
          <div className="bg-rose-950/60 border border-rose-800/60 rounded-xl p-4 flex items-center space-x-3 text-xs text-rose-300">
            <AlertCircle className="w-4 h-4 shrink-0" />
            <span>{error}</span>
          </div>
        )}

        {isLoading ? (
          <div className="min-h-[400px] flex items-center justify-center text-gray-400">
            <Loader2 className="w-6 h-6 animate-spin text-indigo-500 mr-2" />
            <span className="text-sm">Calculating Analytics & Insights...</span>
          </div>
        ) : !overview ? (
          <div className="bg-slate-900 border border-slate-800 rounded-2xl p-12 text-center text-gray-400 text-xs">
            No study metrics recorded for this range.
          </div>
        ) : (
          <div className="space-y-8">
            {/* Top 6 Metric Cards */}
            <div className="grid grid-cols-2 lg:grid-cols-6 gap-4">
              {/* Study Time */}
              <div className="bg-slate-900 border border-slate-800 rounded-2xl p-5 space-y-2">
                <div className="flex items-center justify-between text-xs text-gray-400">
                  <span className="font-semibold">Study Time</span>
                  <Clock className="w-4 h-4 text-indigo-400" />
                </div>
                <div className="text-2xl font-bold text-white tracking-tight">
                  {formatHoursMins(overview.totalStudySeconds)}
                </div>
                {overview.studyTimeChangePercentage !== undefined && overview.studyTimeChangePercentage !== null ? (
                  <div className="flex items-center space-x-1 text-[11px] font-bold">
                    {overview.studyTimeChangePercentage >= 0 ? (
                      <span className="text-emerald-400 flex items-center">
                        <ArrowUpRight className="w-3.5 h-3.5" />
                        +{overview.studyTimeChangePercentage}%
                      </span>
                    ) : (
                      <span className="text-rose-400 flex items-center">
                        <ArrowDownRight className="w-3.5 h-3.5" />
                        {overview.studyTimeChangePercentage}%
                      </span>
                    )}
                    <span className="text-gray-500 text-[10px]">vs prior</span>
                  </div>
                ) : (
                  <div className="text-[10px] text-gray-500">In this period</div>
                )}
              </div>

              {/* Completed Sessions */}
              <div className="bg-slate-900 border border-slate-800 rounded-2xl p-5 space-y-2">
                <div className="flex items-center justify-between text-xs text-gray-400">
                  <span className="font-semibold">Sessions</span>
                  <Sparkles className="w-4 h-4 text-emerald-400" />
                </div>
                <div className="text-2xl font-bold text-emerald-400 tracking-tight">
                  {overview.completedSessions}
                </div>
                {overview.sessionsChangeCount !== undefined && overview.sessionsChangeCount !== null ? (
                  <div className="text-[10px] text-gray-400 font-semibold">
                    {overview.sessionsChangeCount >= 0 ? `+${overview.sessionsChangeCount}` : overview.sessionsChangeCount} vs prior
                  </div>
                ) : (
                  <div className="text-[10px] text-gray-500">Completed</div>
                )}
              </div>

              {/* Average Duration */}
              <div className="bg-slate-900 border border-slate-800 rounded-2xl p-5 space-y-2">
                <div className="flex items-center justify-between text-xs text-gray-400">
                  <span className="font-semibold">Avg Session</span>
                  <BarChart3 className="w-4 h-4 text-indigo-400" />
                </div>
                <div className="text-2xl font-bold text-white tracking-tight">
                  {formatHoursMins(overview.averageSessionDurationSeconds)}
                </div>
                <div className="text-[10px] text-gray-500">Per focus session</div>
              </div>

              {/* Goal Completion */}
              <div className="bg-slate-900 border border-slate-800 rounded-2xl p-5 space-y-2">
                <div className="flex items-center justify-between text-xs text-gray-400">
                  <span className="font-semibold">Goals</span>
                  <Target className="w-4 h-4 text-purple-400" />
                </div>
                <div className="text-2xl font-bold text-purple-300 tracking-tight">
                  {overview.completedGoals} / {overview.totalGoals}
                </div>
                <div className="text-[10px] text-gray-500">
                  {overview.totalGoals > 0
                    ? `${Math.round((overview.completedGoals / overview.totalGoals) * 100)}% completed`
                    : 'No active goals'}
                </div>
              </div>

              {/* Schedule Adherence */}
              <div className="bg-slate-900 border border-slate-800 rounded-2xl p-5 space-y-2">
                <div className="flex items-center justify-between text-xs text-gray-400">
                  <span className="font-semibold">Adherence</span>
                  <Calendar className="w-4 h-4 text-indigo-400" />
                </div>
                <div className="text-2xl font-bold text-white tracking-tight">
                  {overview.scheduleAdherencePercentage}%
                </div>
                {overview.adherenceChangePoints !== undefined && overview.adherenceChangePoints !== null ? (
                  <div className="text-[10px] font-semibold text-gray-400">
                    {overview.adherenceChangePoints >= 0 ? `+${overview.adherenceChangePoints}% pts` : `${overview.adherenceChangePoints}% pts`}
                  </div>
                ) : (
                  <div className="text-[10px] text-gray-500">Planned blocks</div>
                )}
              </div>

              {/* Current Streak */}
              <div className="bg-gradient-to-br from-amber-950/40 to-slate-900 border border-amber-800/40 rounded-2xl p-5 space-y-2">
                <div className="flex items-center justify-between text-xs text-amber-300">
                  <span className="font-semibold">Streak</span>
                  <Flame className="w-4 h-4 text-amber-400 fill-amber-400" />
                </div>
                <div className="text-2xl font-bold text-amber-400 tracking-tight flex items-center space-x-1">
                  <span>{overview.currentStreak}</span>
                  <span className="text-xs font-semibold text-amber-300">days</span>
                </div>
                <div className="text-[10px] text-gray-400">
                  Best: {overview.longestStreak} days
                </div>
              </div>
            </div>

            {/* Daily Study Trend Chart */}
            <div className="bg-slate-900 border border-slate-800 rounded-2xl p-6 sm:p-8 space-y-6 shadow-xl">
              <div className="flex items-center justify-between">
                <div>
                  <h3 className="text-base font-bold text-white tracking-tight">Daily Study Trend</h3>
                  <p className="text-xs text-gray-400">Daily focus volume and consistency</p>
                </div>
                <div className="text-xs font-mono text-indigo-300 font-bold bg-indigo-950/60 border border-indigo-800/60 px-3 py-1.5 rounded-xl">
                  Total: {formatHoursMins(trend?.totalStudySeconds)}
                </div>
              </div>

              {/* Bar Chart Visualization */}
              {!trend || trend.dailyPoints.length === 0 ? (
                <div className="min-h-[180px] flex items-center justify-center text-xs text-gray-500">
                  No daily study sessions logged in this timeframe.
                </div>
              ) : (
                <div className="space-y-4 pt-2">
                  <div className="grid grid-cols-7 sm:grid-cols-7 md:grid-flow-col gap-2 items-end h-44 pb-2 border-b border-slate-800">
                    {trend.dailyPoints.map((pt) => {
                      const maxSecs = getMaxTrendSeconds();
                      const heightPct = Math.max(8, (pt.studySeconds / maxSecs) * 100);
                      const isHigh = pt.studySeconds >= 3600;

                      return (
                        <div key={pt.date} className="flex flex-col items-center justify-end h-full group relative">
                          {/* Tooltip on hover */}
                          <div className="opacity-0 group-hover:opacity-100 transition-opacity absolute -top-12 z-20 bg-slate-950 border border-slate-800 rounded-xl px-2.5 py-1.5 text-center pointer-events-none shadow-xl min-w-[80px]">
                            <div className="text-xs font-bold text-white font-mono">{formatHoursMins(pt.studySeconds)}</div>
                            <div className="text-[10px] text-gray-400">{pt.completedSessions} session(s)</div>
                          </div>

                          {/* Bar */}
                          <div
                            className={`w-full max-w-[44px] rounded-t-xl transition-all duration-500 ${
                              pt.studySeconds > 0
                                ? isHigh
                                  ? 'bg-gradient-to-t from-indigo-600 to-sky-400 group-hover:brightness-125'
                                  : 'bg-indigo-600/80 group-hover:bg-indigo-500'
                                : 'bg-slate-800/50'
                            }`}
                            style={{ height: `${heightPct}%` }}
                          />
                        </div>
                      );
                    })}
                  </div>

                  {/* Day labels */}
                  <div className="grid grid-cols-7 sm:grid-cols-7 md:grid-flow-col gap-2 text-center text-[11px] font-semibold text-gray-400">
                    {trend.dailyPoints.map((pt) => (
                      <div key={pt.date} className="truncate">
                        <span>{pt.dayOfWeek}</span>
                      </div>
                    ))}
                  </div>
                </div>
              )}
            </div>

            {/* Subject Breakdown & Goal Analytics Grid */}
            <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
              {/* Subject Breakdown */}
              <div className="bg-slate-900 border border-slate-800 rounded-2xl p-6 space-y-5 shadow-lg">
                <div className="flex items-center justify-between">
                  <div>
                    <h4 className="text-sm font-bold text-white tracking-tight flex items-center space-x-2">
                      <BookOpen className="w-4 h-4 text-indigo-400" />
                      <span>Subject Breakdown</span>
                    </h4>
                    <p className="text-xs text-gray-400">Time distribution across subjects</p>
                  </div>
                  <Link
                    href="/subjects"
                    className="text-xs font-semibold text-indigo-400 hover:text-indigo-300 flex items-center space-x-0.5"
                  >
                    <span>Manage</span>
                    <ChevronRight className="w-3.5 h-3.5" />
                  </Link>
                </div>

                {!subjects || subjects.subjects.length === 0 ? (
                  <div className="bg-slate-950/60 border border-slate-800/80 rounded-xl p-8 text-center text-xs text-gray-500">
                    No subjects studied in this period.
                  </div>
                ) : (
                  <div className="space-y-3.5">
                    {subjects.subjects.map((sub) => (
                      <div key={sub.subjectId} className="space-y-1.5">
                        <div className="flex items-center justify-between text-xs">
                          <div className="flex items-center space-x-2 min-w-0">
                            <span
                              className="w-2.5 h-2.5 rounded-full shrink-0"
                              style={{ backgroundColor: sub.subjectColor || '#4F46E5' }}
                            />
                            <span className="font-bold text-white truncate">{sub.subjectName}</span>
                          </div>
                          <div className="flex items-center space-x-3 shrink-0 font-mono">
                            <span className="text-gray-300 font-semibold">{formatHoursMins(sub.totalSeconds)}</span>
                            <span className="text-indigo-400 font-bold w-10 text-right">{sub.percentage}%</span>
                          </div>
                        </div>
                        {/* Progress Bar */}
                        <div className="w-full bg-slate-800 h-1.5 rounded-full overflow-hidden">
                          <div
                            className="h-full rounded-full transition-all duration-500"
                            style={{
                              width: `${sub.percentage}%`,
                              backgroundColor: sub.subjectColor || '#4F46E5',
                            }}
                          />
                        </div>
                      </div>
                    ))}
                  </div>
                )}
              </div>

              {/* Schedule Adherence & Goal Performance */}
              <div className="bg-slate-900 border border-slate-800 rounded-2xl p-6 space-y-5 shadow-lg flex flex-col justify-between">
                <div className="space-y-4">
                  <div className="flex items-center justify-between">
                    <div>
                      <h4 className="text-sm font-bold text-white tracking-tight flex items-center space-x-2">
                        <Calendar className="w-4 h-4 text-emerald-400" />
                        <span>Schedule Performance</span>
                      </h4>
                      <p className="text-xs text-gray-400">Planned vs completed timetable blocks</p>
                    </div>
                    <Link
                      href="/schedule"
                      className="text-xs font-semibold text-emerald-400 hover:text-emerald-300 flex items-center space-x-0.5"
                    >
                      <span>Timetable</span>
                      <ChevronRight className="w-3.5 h-3.5" />
                    </Link>
                  </div>

                  {schedule && (
                    <div className="grid grid-cols-2 gap-3 pt-1">
                      <div className="bg-slate-950/80 border border-slate-800 rounded-xl p-4 space-y-1">
                        <span className="text-[11px] font-semibold text-gray-400 block">Planned Study</span>
                        <div className="text-base font-bold text-white font-mono">
                          {formatHoursMins(schedule.plannedStudySeconds)}
                        </div>
                        <span className="text-[10px] text-gray-500">{schedule.totalStudyBlocks} study blocks</span>
                      </div>

                      <div className="bg-slate-950/80 border border-slate-800 rounded-xl p-4 space-y-1">
                        <span className="text-[11px] font-semibold text-gray-400 block">Completed Blocks</span>
                        <div className="text-base font-bold text-emerald-400 font-mono">
                          {schedule.completedBlocks}
                        </div>
                        <span className="text-[10px] text-rose-400/80">{schedule.skippedBlocks} skipped</span>
                      </div>
                    </div>
                  )}

                  {/* Goal Completion Rate mini-card */}
                  {goals && (
                    <div className="bg-slate-950/80 border border-slate-800 rounded-xl p-4 flex items-center justify-between gap-4">
                      <div className="space-y-0.5">
                        <div className="flex items-center space-x-1.5 text-xs font-bold text-purple-300">
                          <Target className="w-3.5 h-3.5" />
                          <span>Goal Progress</span>
                        </div>
                        <p className="text-[11px] text-gray-400">
                          {goals.goalsCompleted} of {goals.goalsCreated > 0 ? goals.goalsCreated : (goals.goalsCompleted + goals.activeGoals)} target goals achieved
                        </p>
                      </div>
                      <div className="text-right shrink-0">
                        <span className="text-xl font-bold text-white font-mono">{goals.completionRate}%</span>
                        <span className="text-[10px] text-gray-500 block">completion rate</span>
                      </div>
                    </div>
                  )}
                </div>

                {/* Shared Study highlight if any */}
                {overview.sharedStudySeconds > 0 && (
                  <div className="bg-indigo-950/40 border border-indigo-800/40 rounded-xl p-3.5 flex items-center justify-between text-xs text-indigo-300">
                    <div className="flex items-center space-x-2">
                      <Layers className="w-4 h-4 text-indigo-400" />
                      <span>Shared Study Sessions</span>
                    </div>
                    <span className="font-mono font-bold">{formatHoursMins(overview.sharedStudySeconds)}</span>
                  </div>
                )}
              </div>
            </div>

            {/* Evidence-Based Productivity Insights */}
            <div className="space-y-4">
              <div className="flex items-center space-x-2">
                <Sparkles className="w-4 h-4 text-indigo-400" />
                <h3 className="text-base font-bold text-white tracking-tight">Your Productivity Insights</h3>
              </div>

              {!insights || insights.insights.length === 0 ? (
                <div className="bg-slate-900 border border-slate-800 rounded-2xl p-8 text-center text-xs text-gray-500">
                  Keep studying to generate insights.
                </div>
              ) : (
                <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-4">
                  {insights.insights.map((ins) => (
                    <div
                      key={ins.id}
                      className="bg-slate-900 border border-slate-800 hover:border-slate-700 rounded-2xl p-5 space-y-2.5 transition-all shadow-md"
                    >
                      <div className="flex items-center space-x-2">
                        <span
                          className={`text-[10px] font-extrabold px-2 py-0.5 rounded-full border ${
                            ins.type === 'IMPROVEMENT'
                              ? 'bg-emerald-950 text-emerald-300 border-emerald-800'
                              : ins.type === 'STREAK'
                              ? 'bg-amber-950 text-amber-300 border-amber-800'
                              : ins.type === 'SCHEDULE'
                              ? 'bg-purple-950 text-purple-300 border-purple-800'
                              : 'bg-indigo-950 text-indigo-300 border-indigo-800'
                          }`}
                        >
                          {ins.type}
                        </span>
                      </div>
                      <h5 className="text-sm font-bold text-white leading-snug">{ins.title}</h5>
                      <p className="text-xs text-gray-400 leading-relaxed">{ins.description}</p>
                    </div>
                  ))}
                </div>
              )}
            </div>
          </div>
        )}
      </div>
    </AppLayout>
  );
}
