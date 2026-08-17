'use client';

import React, { useState, useEffect, useCallback } from 'react';
import { useRouter } from 'next/navigation';
import { useAuth } from '@/lib/auth/AuthContext';
import {
  ActivityEventDto,
  ActivityEventType,
  getUserActivity
} from '@/lib/api/client';
import {
  Activity,
  Clock,
  Target,
  Calendar,
  Users,
  Flame,
  Sparkles,
  ChevronLeft,
  ChevronRight,
  Filter,
  CheckCircle2
} from 'lucide-react';

export default function ActivityPage() {
  const router = useRouter();
  const { user, isLoading: authLoading } = useAuth();

  const [selectedType, setSelectedType] = useState<string>('ALL');
  const [activities, setActivities] = useState<ActivityEventDto[]>([]);
  const [totalElements, setTotalElements] = useState<number>(0);
  const [totalPages, setTotalPages] = useState<number>(1);
  const [page, setPage] = useState<number>(0);
  const [loading, setLoading] = useState<boolean>(true);
  const [error, setError] = useState<string | null>(null);

  const fetchActivities = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const typeParam = selectedType === 'ALL' ? undefined : selectedType;
      const res = await getUserActivity(typeParam, undefined, undefined, page, 20);
      if (res.data) {
        setActivities(res.data.content || []);
        setTotalElements(res.data.totalElements || 0);
        setTotalPages(res.data.totalPages || 1);
      }
    } catch (err: any) {
      setError(err.message || 'Failed to load activity feed');
    } finally {
      setLoading(false);
    }
  }, [selectedType, page]);

  useEffect(() => {
    if (!authLoading && !user) {
      router.push('/login');
      return;
    }
    if (user) {
      fetchActivities();
    }
  }, [user, authLoading, router, fetchActivities]);

  const getActivityIcon = (type: ActivityEventType) => {
    switch (type) {
      case 'FOCUS_SESSION_COMPLETED':
        return <Clock className="w-4 h-4 text-sky-400" />;
      case 'GOAL_COMPLETED':
        return <Target className="w-4 h-4 text-purple-400" />;
      case 'SCHEDULE_COMPLETED':
        return <Calendar className="w-4 h-4 text-emerald-400" />;
      case 'SCHEDULE_SKIPPED':
        return <Calendar className="w-4 h-4 text-rose-400" />;
      case 'PARTNER_CONNECTED':
        return <Users className="w-4 h-4 text-indigo-400" />;
      case 'SHARED_SESSION_COMPLETED':
        return <Sparkles className="w-4 h-4 text-sky-400" />;
      case 'STREAK_MILESTONE':
      case 'STUDY_MILESTONE':
        return <Flame className="w-4 h-4 text-amber-400" />;
      default:
        return <Activity className="w-4 h-4 text-gray-400" />;
    }
  };

  const getActivityBadgeColor = (type: ActivityEventType) => {
    switch (type) {
      case 'FOCUS_SESSION_COMPLETED':
        return 'bg-sky-950/60 border-sky-800/60 text-sky-300';
      case 'GOAL_COMPLETED':
        return 'bg-purple-950/60 border-purple-800/60 text-purple-300';
      case 'SCHEDULE_COMPLETED':
        return 'bg-emerald-950/60 border-emerald-800/60 text-emerald-300';
      case 'SCHEDULE_SKIPPED':
        return 'bg-rose-950/60 border-rose-800/60 text-rose-300';
      case 'PARTNER_CONNECTED':
        return 'bg-indigo-950/60 border-indigo-800/60 text-indigo-300';
      case 'SHARED_SESSION_COMPLETED':
        return 'bg-sky-950/60 border-sky-800/60 text-sky-300';
      case 'STREAK_MILESTONE':
      case 'STUDY_MILESTONE':
        return 'bg-amber-950/60 border-amber-800/60 text-amber-300';
      default:
        return 'bg-slate-800 border-slate-700 text-gray-300';
    }
  };

  const formatEventTypeName = (type: ActivityEventType) => {
    switch (type) {
      case 'FOCUS_SESSION_COMPLETED':
        return 'Focus Session';
      case 'GOAL_COMPLETED':
        return 'Goal Completed';
      case 'SCHEDULE_COMPLETED':
        return 'Routine Finished';
      case 'SCHEDULE_SKIPPED':
        return 'Routine Skipped';
      case 'PARTNER_CONNECTED':
        return 'Partner Connected';
      case 'SHARED_SESSION_COMPLETED':
        return 'Study Together';
      case 'STREAK_MILESTONE':
        return 'Streak Milestone';
      case 'STUDY_MILESTONE':
        return 'Milestone';
      default:
        return type;
    }
  };

  const groupActivitiesByDate = (list: ActivityEventDto[]) => {
    const groups: { [key: string]: ActivityEventDto[] } = {};
    list.forEach((item) => {
      const date = new Date(item.createdAt);
      const today = new Date();
      const yesterday = new Date();
      yesterday.setDate(today.getDate() - 1);

      let key = date.toLocaleDateString(undefined, {
        month: 'short',
        day: 'numeric',
        year: 'numeric',
      });

      if (date.toDateString() === today.toDateString()) {
        key = 'Today';
      } else if (date.toDateString() === yesterday.toDateString()) {
        key = 'Yesterday';
      }

      if (!groups[key]) groups[key] = [];
      groups[key].push(item);
    });
    return groups;
  };

  const formatTimeOnly = (dateStr: string) => {
    try {
      return new Date(dateStr).toLocaleTimeString(undefined, {
        hour: '2-digit',
        minute: '2-digit',
      });
    } catch {
      return '';
    }
  };

  if (authLoading) {
    return (
      <div className="flex items-center justify-center min-h-[60vh]">
        <div className="animate-spin rounded-full h-8 w-8 border-b-2 border-indigo-500" />
      </div>
    );
  }

  const grouped = groupActivitiesByDate(activities);

  return (
    <div className="max-w-5xl mx-auto space-y-6 pb-12">
      {/* Header */}
      <div className="bg-slate-900 border border-slate-800 rounded-3xl p-6 sm:p-8 shadow-xl relative overflow-hidden">
        <div className="absolute top-0 right-0 w-80 h-80 bg-sky-600/10 rounded-full blur-3xl pointer-events-none -mr-20 -mt-20" />

        <div className="relative z-10 space-y-1.5">
          <div className="inline-flex items-center space-x-2 px-3 py-1 bg-sky-950/60 border border-sky-800/60 rounded-full text-[11px] font-semibold text-sky-400">
            <Activity className="w-3 h-3" />
            <span>Timeline Chronicle</span>
          </div>
          <h1 className="text-2xl sm:text-3xl font-extrabold text-white tracking-tight">
            Activity Feed
          </h1>
          <p className="text-xs sm:text-sm text-gray-400 max-w-xl">
            A chronological timeline of your study milestones, completed goals, focused sessions, and partner accountability.
          </p>
        </div>

        {/* Filter Pills */}
        <div className="mt-6 flex items-center space-x-2 overflow-x-auto pb-1 scrollbar-none">
          <span className="text-xs text-gray-500 font-semibold flex items-center space-x-1 shrink-0 pr-1">
            <Filter className="w-3.5 h-3.5" />
            <span>Filter:</span>
          </span>
          {[
            { label: 'All Activities', value: 'ALL' },
            { label: 'Focus Sessions', value: 'FOCUS_SESSION_COMPLETED' },
            { label: 'Goals', value: 'GOAL_COMPLETED' },
            { label: 'Schedule', value: 'SCHEDULE_COMPLETED' },
            { label: 'Streaks', value: 'STREAK_MILESTONE' },
            { label: 'Partners', value: 'PARTNER_CONNECTED' },
          ].map((filter) => (
            <button
              key={filter.value}
              onClick={() => {
                setSelectedType(filter.value);
                setPage(0);
              }}
              className={`px-3 py-1.5 rounded-xl text-xs font-semibold whitespace-nowrap transition-all cursor-pointer ${
                selectedType === filter.value
                  ? 'bg-indigo-600 text-white shadow-md shadow-indigo-600/20'
                  : 'bg-slate-800/80 hover:bg-slate-800 text-gray-300 border border-slate-700/60'
              }`}
            >
              {filter.label}
            </button>
          ))}
        </div>
      </div>

      {/* Error Message */}
      {error && (
        <div className="p-4 bg-rose-950/40 border border-rose-800 text-rose-300 rounded-2xl text-xs">
          {error}
        </div>
      )}

      {/* Activities Timeline */}
      {loading ? (
        <div className="p-12 text-center">
          <div className="inline-block animate-spin rounded-full h-8 w-8 border-b-2 border-indigo-500 mb-3" />
          <p className="text-xs text-gray-500 font-medium">Fetching activities...</p>
        </div>
      ) : activities.length === 0 ? (
        <div className="bg-slate-900 border border-slate-800 rounded-3xl p-12 text-center space-y-3 shadow-lg">
          <div className="w-12 h-12 rounded-2xl bg-slate-800 border border-slate-700/80 flex items-center justify-center mx-auto text-gray-400">
            <Activity className="w-6 h-6" />
          </div>
          <h3 className="text-base font-bold text-white">No activity found</h3>
          <p className="text-xs text-gray-400 max-w-sm mx-auto">
            {selectedType !== 'ALL'
              ? 'No activity records match the selected filter.'
              : 'Complete a focus session, check off a goal, or connect with a partner to start your activity chronicle.'}
          </p>
        </div>
      ) : (
        <div className="space-y-8">
          {Object.entries(grouped).map(([dateKey, items]) => (
            <div key={dateKey} className="space-y-3">
              {/* Day Header */}
              <div className="flex items-center space-x-3">
                <span className="text-xs font-extrabold uppercase tracking-wider text-indigo-400 bg-indigo-950/40 border border-indigo-900/60 px-3 py-1 rounded-lg">
                  {dateKey}
                </span>
                <div className="flex-1 h-px bg-slate-800" />
              </div>

              {/* Items in Day */}
              <div className="relative pl-6 space-y-3 border-l border-slate-800 ml-3.5">
                {items.map((item) => (
                  <div
                    key={item.id}
                    className="relative bg-slate-900/60 hover:bg-slate-900 border border-slate-800 hover:border-slate-700/80 rounded-2xl p-4 sm:p-5 transition-all shadow-sm flex items-start space-x-4"
                  >
                    {/* Timeline node icon */}
                    <div className="w-8 h-8 rounded-xl bg-slate-800 border border-slate-700 flex items-center justify-center shrink-0 shadow-inner">
                      {getActivityIcon(item.eventType)}
                    </div>

                    <div className="flex-1 min-w-0 space-y-1">
                      <div className="flex items-center justify-between gap-2">
                        <div className="flex items-center space-x-2 flex-wrap gap-y-1">
                          <span
                            className={`text-[10px] font-bold px-2 py-0.5 rounded-full border ${getActivityBadgeColor(
                              item.eventType
                            )}`}
                          >
                            {formatEventTypeName(item.eventType)}
                          </span>
                          {item.actorDisplayName && (
                            <span className="text-[11px] text-gray-400 font-medium">
                              with {item.actorDisplayName}
                            </span>
                          )}
                        </div>
                        <span className="text-[11px] text-gray-500 font-mono shrink-0">
                          {formatTimeOnly(item.createdAt)}
                        </span>
                      </div>

                      <p className="text-xs sm:text-sm text-gray-200 font-medium leading-relaxed">
                        {item.description}
                      </p>
                    </div>
                  </div>
                ))}
              </div>
            </div>
          ))}

          {/* Pagination */}
          {totalPages > 1 && (
            <div className="pt-4 flex items-center justify-between text-xs text-gray-400">
              <span>
                Showing page {page + 1} of {totalPages} ({totalElements} events)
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
