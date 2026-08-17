'use client';

import React, { useState, useEffect } from 'react';
import { AppLayout } from '@/components/layout/AppLayout';
import {
  getUserProfile,
  updateUserProfile,
  getUserPrivacy,
  updateUserPrivacy,
  getReminderPreferences,
  updateReminderPreferences,
  UserProfileResponse,
  ScheduleVisibility,
  ReminderPreferencesDto
} from '@/lib/api/client';
import {
  User,
  Mail,
  Building,
  Globe,
  Shield,
  Calendar,
  Save,
  RotateCcw,
  CheckCircle2,
  AlertCircle,
  Loader2,
  Lock,
  Bell,
  Moon
} from 'lucide-react';

export default function ProfilePage() {
  const [profile, setProfile] = useState<UserProfileResponse | null>(null);
  const [isLoading, setIsLoading] = useState(true);

  // Form states
  const [formData, setFormData] = useState({
    firstName: '',
    lastName: '',
    displayName: '',
    institution: '',
    timezone: 'UTC',
  });

  const [privacyData, setPrivacyData] = useState({
    scheduleVisibility: 'PARTNERS_ONLY' as ScheduleVisibility,
    sessionVisibility: 'PARTNERS_ONLY' as ScheduleVisibility,
    statsVisibility: 'PARTNERS_ONLY' as ScheduleVisibility,
  });

  const [reminderData, setReminderData] = useState({
    scheduleRemindersEnabled: true,
    goalRemindersEnabled: true,
    dailySummaryEnabled: true,
    streakRemindersEnabled: true,
    quietHoursEnabled: true,
    quietHoursStart: '22:00',
    quietHoursEnd: '07:00',
  });

  // UI status states
  const [profileSaving, setProfileSaving] = useState(false);
  const [privacySaving, setPrivacySaving] = useState(false);
  const [reminderSaving, setReminderSaving] = useState(false);
  const [profileSuccess, setProfileSuccess] = useState<string | null>(null);
  const [privacySuccess, setPrivacySuccess] = useState<string | null>(null);
  const [reminderSuccess, setReminderSuccess] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);

  const fetchProfileData = async () => {
    setIsLoading(true);
    setError(null);
    try {
      const [profileRes, privacyRes, reminderRes] = await Promise.all([
        getUserProfile(),
        getUserPrivacy(),
        getReminderPreferences().catch(() => ({ data: null })),
      ]);

      const prof = profileRes.data;
      setProfile(prof);
      setFormData({
        firstName: prof.firstName || '',
        lastName: prof.lastName || '',
        displayName: prof.displayName || '',
        institution: prof.institution || '',
        timezone: prof.timezone || 'UTC',
      });

      if (privacyRes.data) {
        setPrivacyData({
          scheduleVisibility: privacyRes.data.scheduleVisibility,
          sessionVisibility: privacyRes.data.sessionVisibility,
          statsVisibility: privacyRes.data.statsVisibility,
        });
      }

      if (reminderRes.data) {
        setReminderData({
          scheduleRemindersEnabled: reminderRes.data.scheduleRemindersEnabled,
          goalRemindersEnabled: reminderRes.data.goalRemindersEnabled,
          dailySummaryEnabled: reminderRes.data.dailySummaryEnabled,
          streakRemindersEnabled: reminderRes.data.streakRemindersEnabled,
          quietHoursEnabled: reminderRes.data.quietHoursEnabled,
          quietHoursStart: reminderRes.data.quietHoursStart?.substring(0, 5) || '22:00',
          quietHoursEnd: reminderRes.data.quietHoursEnd?.substring(0, 5) || '07:00',
        });
      }
    } catch (err: unknown) {
      if (err instanceof Error) {
        setError(err.message);
      } else {
        setError('Failed to load profile details');
      }
    } finally {
      setIsLoading(false);
    }
  };

  useEffect(() => {
    fetchProfileData();
  }, []);

  const handleResetProfile = () => {
    if (!profile) return;
    setFormData({
      firstName: profile.firstName || '',
      lastName: profile.lastName || '',
      displayName: profile.displayName || '',
      institution: profile.institution || '',
      timezone: profile.timezone || 'UTC',
    });
    setProfileSuccess(null);
    setError(null);
  };

  const handleProfileSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setProfileSaving(true);
    setProfileSuccess(null);
    setError(null);

    try {
      const res = await updateUserProfile(formData);
      setProfile(res.data);
      setProfileSuccess('Profile details updated successfully');
    } catch (err: unknown) {
      if (err instanceof Error) {
        setError(err.message);
      } else {
        setError('Failed to update profile');
      }
    } finally {
      setProfileSaving(false);
    }
  };

  const handlePrivacySubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setPrivacySaving(true);
    setPrivacySuccess(null);
    setError(null);

    try {
      await updateUserPrivacy(privacyData);
      setPrivacySuccess('Privacy settings updated successfully');
    } catch (err: unknown) {
      if (err instanceof Error) {
        setError(err.message);
      } else {
        setError('Failed to update privacy settings');
      }
    } finally {
      setPrivacySaving(false);
    }
  };

  const handleReminderSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setReminderSaving(true);
    setReminderSuccess(null);
    setError(null);

    try {
      await updateReminderPreferences({
        ...reminderData,
        quietHoursStart: `${reminderData.quietHoursStart}:00`,
        quietHoursEnd: `${reminderData.quietHoursEnd}:00`,
      });
      setReminderSuccess('Reminder preferences & quiet hours updated successfully');
    } catch (err: unknown) {
      if (err instanceof Error) {
        setError(err.message);
      } else {
        setError('Failed to update reminder preferences');
      }
    } finally {
      setReminderSaving(false);
    }
  };

  if (isLoading) {
    return (
      <AppLayout>
        <div className="min-h-[400px] flex items-center justify-center text-gray-400 text-sm">
          <div className="flex items-center space-x-2">
            <Loader2 className="w-5 h-5 animate-spin text-indigo-500" />
            <span>Fetching profile settings...</span>
          </div>
        </div>
      </AppLayout>
    );
  }

  return (
    <AppLayout>
      <div className="max-w-4xl mx-auto space-y-8">
        {/* Header Title */}
        <div className="space-y-1">
          <h2 className="text-2xl font-bold text-white tracking-tight">Account & Profile Settings</h2>
          <p className="text-xs text-gray-400">Manage your display profile attributes and partner privacy preferences</p>
        </div>

        {error && (
          <div className="bg-rose-950/60 border border-rose-800/60 rounded-xl p-4 flex items-start space-x-3 text-xs text-rose-300">
            <AlertCircle className="w-4 h-4 text-rose-400 shrink-0 mt-0.5" />
            <span>{error}</span>
          </div>
        )}

        {/* Profile Card */}
        <div className="bg-slate-900 border border-slate-800 rounded-2xl p-6 sm:p-8 space-y-6 shadow-xl">
          <div className="flex items-center justify-between border-b border-slate-800 pb-4">
            <div className="flex items-center space-x-3">
              <User className="w-5 h-5 text-indigo-400" />
              <h3 className="text-lg font-bold text-white">Personal Information</h3>
            </div>

            {profileSuccess && (
              <div className="flex items-center space-x-2 text-xs font-semibold text-emerald-400 bg-emerald-950/60 border border-emerald-800/60 px-3 py-1 rounded-full">
                <CheckCircle2 className="w-3.5 h-3.5" />
                <span>{profileSuccess}</span>
              </div>
            )}
          </div>

          <form onSubmit={handleProfileSubmit} className="space-y-6">
            {/* Read Only Email */}
            <div className="space-y-1.5">
              <label className="text-xs font-medium text-gray-400 flex items-center space-x-2">
                <Mail className="w-3.5 h-3.5 text-gray-500" />
                <span>Email Address (Read-only)</span>
              </label>
              <div className="flex items-center justify-between bg-slate-950/80 border border-slate-800 rounded-lg px-3.5 py-2.5 text-sm text-gray-400">
                <span>{profile?.email}</span>
                <Lock className="w-4 h-4 text-gray-600" />
              </div>
            </div>

            <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
              <div className="space-y-1.5">
                <label className="text-xs font-medium text-gray-300">First Name</label>
                <input
                  type="text"
                  required
                  value={formData.firstName}
                  onChange={(e) => setFormData({ ...formData, firstName: e.target.value })}
                  className="w-full bg-slate-950/80 border border-slate-800 rounded-lg px-3.5 py-2.5 text-sm text-white focus:outline-none focus:border-indigo-500 transition-colors"
                />
              </div>

              <div className="space-y-1.5">
                <label className="text-xs font-medium text-gray-300">Last Name</label>
                <input
                  type="text"
                  required
                  value={formData.lastName}
                  onChange={(e) => setFormData({ ...formData, lastName: e.target.value })}
                  className="w-full bg-slate-950/80 border border-slate-800 rounded-lg px-3.5 py-2.5 text-sm text-white focus:outline-none focus:border-indigo-500 transition-colors"
                />
              </div>
            </div>

            <div className="space-y-1.5">
              <label className="text-xs font-medium text-gray-300">Display Name</label>
              <input
                type="text"
                required
                value={formData.displayName}
                onChange={(e) => setFormData({ ...formData, displayName: e.target.value })}
                className="w-full bg-slate-950/80 border border-slate-800 rounded-lg px-3.5 py-2.5 text-sm text-white focus:outline-none focus:border-indigo-500 transition-colors"
              />
            </div>

            <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
              <div className="space-y-1.5">
                <label className="text-xs font-medium text-gray-300 flex items-center space-x-1.5">
                  <Building className="w-3.5 h-3.5 text-indigo-400" />
                  <span>Institution / College</span>
                </label>
                <input
                  type="text"
                  value={formData.institution}
                  onChange={(e) => setFormData({ ...formData, institution: e.target.value })}
                  placeholder="MIT / Stanford / University"
                  className="w-full bg-slate-950/80 border border-slate-800 rounded-lg px-3.5 py-2.5 text-sm text-white focus:outline-none focus:border-indigo-500 transition-colors"
                />
              </div>

              <div className="space-y-1.5">
                <label className="text-xs font-medium text-gray-300 flex items-center space-x-1.5">
                  <Globe className="w-3.5 h-3.5 text-indigo-400" />
                  <span>Timezone</span>
                </label>
                <select
                  value={formData.timezone}
                  onChange={(e) => setFormData({ ...formData, timezone: e.target.value })}
                  className="w-full bg-slate-950/80 border border-slate-800 rounded-lg px-3.5 py-2.5 text-sm text-white focus:outline-none focus:border-indigo-500 transition-colors"
                >
                  <option value="UTC">UTC (Coordinated Universal Time)</option>
                  <option value="America/New_York">EST (New York)</option>
                  <option value="America/Los_Angeles">PST (Los Angeles)</option>
                  <option value="Europe/London">GMT (London)</option>
                  <option value="Asia/Kolkata">IST (Kolkata)</option>
                  <option value="Asia/Tokyo">JST (Tokyo)</option>
                </select>
              </div>
            </div>

            {/* Read only info summary */}
            <div className="grid grid-cols-1 sm:grid-cols-3 gap-4 pt-2 border-t border-slate-800/80">
              <div className="bg-slate-950/60 p-3 rounded-lg border border-slate-800 text-xs">
                <span className="text-gray-400 block">Account Status</span>
                <span className="font-semibold text-emerald-400">{profile?.status}</span>
              </div>
              <div className="bg-slate-950/60 p-3 rounded-lg border border-slate-800 text-xs">
                <span className="text-gray-400 block">System Role</span>
                <span className="font-semibold text-indigo-300">{profile?.role}</span>
              </div>
              <div className="bg-slate-950/60 p-3 rounded-lg border border-slate-800 text-xs">
                <span className="text-gray-400 block">Member Since</span>
                <span className="font-semibold text-white">
                  {profile?.createdAt ? new Date(profile.createdAt).toLocaleDateString() : 'N/A'}
                </span>
              </div>
            </div>

            <div className="flex items-center justify-end space-x-3 pt-4">
              <button
                type="button"
                onClick={handleResetProfile}
                className="inline-flex items-center space-x-2 px-4 py-2.5 rounded-lg border border-slate-700 bg-slate-800 hover:bg-slate-700 text-xs font-semibold text-gray-300 transition-colors cursor-pointer"
              >
                <RotateCcw className="w-3.5 h-3.5" />
                <span>Reset</span>
              </button>

              <button
                type="submit"
                disabled={profileSaving}
                className="inline-flex items-center space-x-2 px-5 py-2.5 rounded-lg bg-indigo-600 hover:bg-indigo-500 disabled:opacity-50 text-xs font-semibold text-white transition-colors cursor-pointer"
              >
                {profileSaving ? (
                  <Loader2 className="w-4 h-4 animate-spin" />
                ) : (
                  <Save className="w-4 h-4" />
                )}
                <span>Save Changes</span>
              </button>
            </div>
          </form>
        </div>

        {/* Privacy Settings Card */}
        <div className="bg-slate-900 border border-slate-800 rounded-2xl p-6 sm:p-8 space-y-6 shadow-xl">
          <div className="flex items-center justify-between border-b border-slate-800 pb-4">
            <div className="flex items-center space-x-3">
              <Shield className="w-5 h-5 text-indigo-400" />
              <div>
                <h3 className="text-lg font-bold text-white">Partner & Visibility Privacy Controls</h3>
                <p className="text-xs text-gray-400">Establish visibility rules for future study partner features</p>
              </div>
            </div>

            {privacySuccess && (
              <div className="flex items-center space-x-2 text-xs font-semibold text-emerald-400 bg-emerald-950/60 border border-emerald-800/60 px-3 py-1 rounded-full">
                <CheckCircle2 className="w-3.5 h-3.5" />
                <span>{privacySuccess}</span>
              </div>
            )}
          </div>

          <form onSubmit={handlePrivacySubmit} className="space-y-6">
            <div className="grid grid-cols-1 sm:grid-cols-3 gap-6">
              <div className="space-y-2">
                <label className="text-xs font-semibold text-gray-300">Schedule Visibility</label>
                <select
                  value={privacyData.scheduleVisibility}
                  onChange={(e) => setPrivacyData({ ...privacyData, scheduleVisibility: e.target.value as ScheduleVisibility })}
                  className="w-full bg-slate-950/80 border border-slate-800 rounded-lg px-3.5 py-2.5 text-xs text-white focus:outline-none focus:border-indigo-500"
                >
                  <option value="PRIVATE">Private (Only Me)</option>
                  <option value="PARTNERS_ONLY">Partners Only</option>
                  <option value="PUBLIC">Public</option>
                </select>
                <p className="text-[11px] text-gray-500">Controls who can view your weekly timetables.</p>
              </div>

              <div className="space-y-2">
                <label className="text-xs font-semibold text-gray-300">Session Visibility</label>
                <select
                  value={privacyData.sessionVisibility}
                  onChange={(e) => setPrivacyData({ ...privacyData, sessionVisibility: e.target.value as ScheduleVisibility })}
                  className="w-full bg-slate-950/80 border border-slate-800 rounded-lg px-3.5 py-2.5 text-xs text-white focus:outline-none focus:border-indigo-500"
                >
                  <option value="PRIVATE">Private (Only Me)</option>
                  <option value="PARTNERS_ONLY">Partners Only</option>
                  <option value="PUBLIC">Public</option>
                </select>
                <p className="text-[11px] text-gray-500">Controls real-time focus session status visibility.</p>
              </div>

              <div className="space-y-2">
                <label className="text-xs font-semibold text-gray-300">Statistics Visibility</label>
                <select
                  value={privacyData.statsVisibility}
                  onChange={(e) => setPrivacyData({ ...privacyData, statsVisibility: e.target.value as ScheduleVisibility })}
                  className="w-full bg-slate-950/80 border border-slate-800 rounded-lg px-3.5 py-2.5 text-xs text-white focus:outline-none focus:border-indigo-500"
                >
                  <option value="PRIVATE">Private (Only Me)</option>
                  <option value="PARTNERS_ONLY">Partners Only</option>
                  <option value="PUBLIC">Public</option>
                </select>
                <p className="text-[11px] text-gray-500">Controls study streaks & statistics leaderboard visibility.</p>
              </div>
            </div>

            <div className="flex items-center justify-end pt-4">
              <button
                type="submit"
                disabled={privacySaving}
                className="inline-flex items-center space-x-2 px-5 py-2.5 rounded-lg bg-indigo-600 hover:bg-indigo-500 disabled:opacity-50 text-xs font-semibold text-white transition-colors cursor-pointer"
              >
                {privacySaving ? (
                  <Loader2 className="w-4 h-4 animate-spin" />
                ) : (
                  <Save className="w-4 h-4" />
                )}
                <span>Save Privacy Preferences</span>
              </button>
            </div>
          </form>
        </div>

        {/* 3. Smart Reminders & Quiet Hours */}
        <div className="bg-slate-900 border border-slate-800 rounded-2xl p-6 sm:p-8 space-y-6 shadow-xl">
          <div className="flex items-center justify-between border-b border-slate-800 pb-5">
            <div className="flex items-center space-x-3">
              <div className="p-2.5 rounded-xl bg-purple-950/50 border border-purple-800/60 text-purple-400">
                <Bell className="w-5 h-5" />
              </div>
              <div>
                <h3 className="text-base font-bold text-white">Smart Reminders & Quiet Hours</h3>
                <p className="text-xs text-gray-400">Configure proactive notifications, quiet hours, and daily summaries.</p>
              </div>
            </div>
          </div>

          {reminderSuccess && (
            <div className="p-3.5 bg-emerald-950/40 border border-emerald-800 text-emerald-300 rounded-xl text-xs flex items-center space-x-2">
              <CheckCircle2 className="w-4 h-4 shrink-0 text-emerald-400" />
              <span>{reminderSuccess}</span>
            </div>
          )}

          <form onSubmit={handleReminderSubmit} className="space-y-6">
            <div className="grid grid-cols-1 md:grid-cols-2 gap-5">
              {/* Schedule Reminders */}
              <div className="p-4 bg-slate-950/50 border border-slate-800 rounded-xl flex items-center justify-between">
                <div className="space-y-0.5 pr-4">
                  <span className="text-xs font-bold text-white">Schedule Reminders</span>
                  <p className="text-[11px] text-gray-400 leading-snug">
                    Receive 15m advance notices and start alerts for planned study routines.
                  </p>
                </div>
                <input
                  type="checkbox"
                  checked={reminderData.scheduleRemindersEnabled}
                  onChange={(e) => setReminderData({ ...reminderData, scheduleRemindersEnabled: e.target.checked })}
                  className="w-4 h-4 rounded text-indigo-600 focus:ring-indigo-500 bg-slate-900 border-slate-700 cursor-pointer"
                />
              </div>

              {/* Goal Reminders */}
              <div className="p-4 bg-slate-950/50 border border-slate-800 rounded-xl flex items-center justify-between">
                <div className="space-y-0.5 pr-4">
                  <span className="text-xs font-bold text-white">Goal Reminders</span>
                  <p className="text-[11px] text-gray-400 leading-snug">
                    Receive 24h deadline warnings and overdue notifications.
                  </p>
                </div>
                <input
                  type="checkbox"
                  checked={reminderData.goalRemindersEnabled}
                  onChange={(e) => setReminderData({ ...reminderData, goalRemindersEnabled: e.target.checked })}
                  className="w-4 h-4 rounded text-indigo-600 focus:ring-indigo-500 bg-slate-900 border-slate-700 cursor-pointer"
                />
              </div>

              {/* Daily Summary */}
              <div className="p-4 bg-slate-950/50 border border-slate-800 rounded-xl flex items-center justify-between">
                <div className="space-y-0.5 pr-4">
                  <span className="text-xs font-bold text-white">Daily Summary Briefing</span>
                  <p className="text-[11px] text-gray-400 leading-snug">
                    Morning notifications outlining today&apos;s planned blocks and active goals.
                  </p>
                </div>
                <input
                  type="checkbox"
                  checked={reminderData.dailySummaryEnabled}
                  onChange={(e) => setReminderData({ ...reminderData, dailySummaryEnabled: e.target.checked })}
                  className="w-4 h-4 rounded text-indigo-600 focus:ring-indigo-500 bg-slate-900 border-slate-700 cursor-pointer"
                />
              </div>

              {/* Streak Reminders */}
              <div className="p-4 bg-slate-950/50 border border-slate-800 rounded-xl flex items-center justify-between">
                <div className="space-y-0.5 pr-4">
                  <span className="text-xs font-bold text-white">Study Streak Alerts</span>
                  <p className="text-[11px] text-gray-400 leading-snug">
                    Evening notifications when your streak is active and pending study today.
                  </p>
                </div>
                <input
                  type="checkbox"
                  checked={reminderData.streakRemindersEnabled}
                  onChange={(e) => setReminderData({ ...reminderData, streakRemindersEnabled: e.target.checked })}
                  className="w-4 h-4 rounded text-indigo-600 focus:ring-indigo-500 bg-slate-900 border-slate-700 cursor-pointer"
                />
              </div>
            </div>

            {/* Quiet Hours Configuration */}
            <div className="p-5 bg-slate-950/60 border border-slate-800/80 rounded-2xl space-y-4">
              <div className="flex items-center justify-between">
                <div className="flex items-center space-x-2.5">
                  <Moon className="w-4 h-4 text-indigo-400" />
                  <span className="text-xs font-bold text-white">Quiet Hours</span>
                </div>
                <input
                  type="checkbox"
                  checked={reminderData.quietHoursEnabled}
                  onChange={(e) => setReminderData({ ...reminderData, quietHoursEnabled: e.target.checked })}
                  className="w-4 h-4 rounded text-indigo-600 focus:ring-indigo-500 bg-slate-900 border-slate-700 cursor-pointer"
                />
              </div>
              <p className="text-[11px] text-gray-400 leading-relaxed">
                Suppress study notifications during specified hours in your local timezone. Reminders will never disturb your sleep or rest periods.
              </p>

              {reminderData.quietHoursEnabled && (
                <div className="grid grid-cols-2 gap-4 pt-2">
                  <div className="space-y-1.5">
                    <label className="text-[11px] font-semibold text-gray-300">Quiet Hours Start</label>
                    <input
                      type="time"
                      value={reminderData.quietHoursStart}
                      onChange={(e) => setReminderData({ ...reminderData, quietHoursStart: e.target.value })}
                      className="w-full bg-slate-900 border border-slate-800 rounded-lg px-3 py-2 text-xs text-white font-mono focus:outline-none focus:border-indigo-500"
                    />
                  </div>
                  <div className="space-y-1.5">
                    <label className="text-[11px] font-semibold text-gray-300">Quiet Hours End</label>
                    <input
                      type="time"
                      value={reminderData.quietHoursEnd}
                      onChange={(e) => setReminderData({ ...reminderData, quietHoursEnd: e.target.value })}
                      className="w-full bg-slate-900 border border-slate-800 rounded-lg px-3 py-2 text-xs text-white font-mono focus:outline-none focus:border-indigo-500"
                    />
                  </div>
                </div>
              )}
            </div>

            <div className="flex items-center justify-end pt-2">
              <button
                type="submit"
                disabled={reminderSaving}
                className="inline-flex items-center space-x-2 px-5 py-2.5 rounded-lg bg-indigo-600 hover:bg-indigo-500 disabled:opacity-50 text-xs font-semibold text-white transition-colors cursor-pointer"
              >
                {reminderSaving ? (
                  <Loader2 className="w-4 h-4 animate-spin" />
                ) : (
                  <Save className="w-4 h-4" />
                )}
                <span>Save Reminder Preferences</span>
              </button>
            </div>
          </form>
        </div>
      </div>
    </AppLayout>
  );
}
