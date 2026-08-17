'use client';

import React, { useState, useEffect } from 'react';
import Link from 'next/link';
import { useAuth } from '@/lib/auth/AuthContext';
import { 
  BookOpen, 
  Calendar, 
  Clock, 
  TrendingUp, 
  BarChart3, 
  Users, 
  CheckCircle2, 
  AlertCircle, 
  RefreshCw, 
  Server, 
  ShieldCheck, 
  Target,
  ArrowRight,
  UserCheck,
  LogIn
} from 'lucide-react';

interface HealthData {
  status?: string;
  service?: string;
  version?: string;
  timestamp?: string;
}

interface ApiResponse<T> {
  success: boolean;
  message: string;
  data: T;
  errors?: unknown;
  timestamp: string;
}

export default function LandingPage() {
  const { user } = useAuth();
  const [health, setHealth] = useState<HealthData | null>(null);
  const [loading, setLoading] = useState<boolean>(false);
  const [error, setError] = useState<string | null>(null);
  const [lastChecked, setLastChecked] = useState<string | null>(null);

  const checkBackendHealth = async () => {
    setLoading(true);
    setError(null);
    try {
      const baseUrl = process.env.NEXT_PUBLIC_API_BASE_URL || 'http://localhost:8080/api';
      const res = await fetch(`${baseUrl}/health`, { cache: 'no-store' });
      if (!res.ok) {
        throw new Error(`HTTP ${res.status} - ${res.statusText}`);
      }
      const result: ApiResponse<HealthData> = await res.json();
      setHealth(result.data);
      setLastChecked(new Date().toLocaleTimeString());
    } catch (err: unknown) {
      if (err instanceof Error) {
        setError(err.message);
      } else {
        setError('Failed to reach backend API');
      }
      setHealth(null);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    checkBackendHealth();
  }, []);

  const cycleSteps = [
    { title: 'PLAN', icon: Target, desc: 'Define target subjects, goals, and daily study objectives.' },
    { title: 'SCHEDULE', icon: Calendar, desc: 'Structure weekly timetables with dedicated study blocks.' },
    { title: 'STUDY', icon: Clock, desc: 'Focus with Pomodoro timers and real-time partner presence.' },
    { title: 'TRACK', icon: CheckCircle2, desc: 'Log focus hours, session completions, and active habits.' },
    { title: 'ANALYZE', icon: BarChart3, desc: 'Review planned vs actual time and productivity trends.' },
    { title: 'IMPROVE', icon: TrendingUp, desc: 'Refine study routines with partner accountability.' },
  ];

  const targetAudiences = [
    { label: 'University Students', desc: 'Semester course preparation & group assignment focus.' },
    { label: 'Competitive Exam Partners', desc: 'GATE, GRE, UPSC, MCAT, & JEE study rigor.' },
    { label: 'Developers & Professionals', desc: 'Upskilling, certifications, & deep work blocks.' },
    { label: 'Mentors & Students', desc: 'Structured guidance, milestone reviews, & accountability.' },
  ];

  return (
    <div className="min-h-screen flex flex-col bg-[#0b0f17] text-gray-100 selection:bg-indigo-600 selection:text-white">
      {/* Header Navigation */}
      <header className="border-b border-gray-800/80 bg-[#0f172a]/60 backdrop-blur-md sticky top-0 z-50">
        <div className="max-w-7xl mx-auto px-6 h-16 flex items-center justify-between">
          <div className="flex items-center space-x-3">
            <div className="w-9 h-9 rounded-lg bg-gradient-to-tr from-indigo-600 to-sky-500 flex items-center justify-center shadow-lg shadow-indigo-500/20">
              <BookOpen className="w-5 h-5 text-white" />
            </div>
            <div>
              <span className="text-xl font-bold tracking-tight text-white">Saathi</span>
              <span className="ml-2 text-xs font-medium text-indigo-400 bg-indigo-950/60 border border-indigo-800/50 px-2 py-0.5 rounded-full">
                Step 3 Auth Ready
              </span>
            </div>
          </div>

          <div className="flex items-center space-x-4">
            {user ? (
              <Link
                href="/account"
                className="inline-flex items-center space-x-2 bg-indigo-600 hover:bg-indigo-500 text-white text-xs font-semibold px-4 py-2 rounded-lg transition-colors"
              >
                <UserCheck className="w-4 h-4" />
                <span>My Account ({user.firstName})</span>
              </Link>
            ) : (
              <div className="flex items-center space-x-3">
                <Link
                  href="/login"
                  className="text-xs text-gray-300 hover:text-white font-medium transition-colors"
                >
                  Sign In
                </Link>
                <Link
                  href="/register"
                  className="inline-flex items-center space-x-1.5 bg-indigo-600 hover:bg-indigo-500 text-white text-xs font-semibold px-4 py-2 rounded-lg transition-colors"
                >
                  <LogIn className="w-3.5 h-3.5" />
                  <span>Get Started</span>
                </Link>
              </div>
            )}
          </div>
        </div>
      </header>

      {/* Main Content */}
      <main className="flex-1 max-w-7xl w-full mx-auto px-6 py-12 space-y-16">
        {/* Hero Banner */}
        <section className="text-center max-w-3xl mx-auto space-y-6 pt-4">
          <div className="inline-flex items-center space-x-2 px-3.5 py-1.5 rounded-full bg-indigo-950/50 border border-indigo-800/60 text-xs font-medium text-indigo-300">
            <ShieldCheck className="w-4 h-4 text-indigo-400" />
            <span>Professional Study & Accountability Platform</span>
          </div>

          <h1 className="text-4xl sm:text-5xl font-extrabold tracking-tight text-white leading-tight">
            Study together.{' '}
            <span className="text-transparent bg-clip-text bg-gradient-to-r from-indigo-400 via-sky-400 to-teal-300">
              Grow together.
            </span>
          </h1>

          <p className="text-lg text-gray-300 leading-relaxed">
            Saathi adds a human accountability layer across your study lifecycle. Built for classmates, study partners, siblings, mentors, and exam preparation partners to maintain focus, track progress, and achieve goals.
          </p>

          {!user && (
            <div className="pt-2 flex items-center justify-center space-x-4">
              <Link
                href="/register"
                className="bg-indigo-600 hover:bg-indigo-500 text-white text-sm font-semibold px-6 py-3 rounded-xl transition-all shadow-lg shadow-indigo-600/30 flex items-center space-x-2"
              >
                <span>Create Free Account</span>
                <ArrowRight className="w-4 h-4" />
              </Link>
              <Link
                href="/login"
                className="bg-slate-800/80 hover:bg-slate-800 border border-slate-700 text-gray-200 text-sm font-semibold px-6 py-3 rounded-xl transition-colors"
              >
                Sign In
              </Link>
            </div>
          )}
        </section>

        {/* Productivity Cycle */}
        <section className="space-y-6">
          <div className="text-center space-y-2">
            <h2 className="text-2xl font-bold text-white tracking-tight">The Core Productivity Cycle</h2>
            <p className="text-sm text-gray-400">Continuous study execution empowered by partner accountability</p>
          </div>

          <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-6 gap-4">
            {cycleSteps.map((step, idx) => {
              const Icon = step.icon;
              return (
                <div 
                  key={step.title}
                  className="bg-slate-900/70 border border-slate-800 hover:border-indigo-500/50 rounded-xl p-5 transition-all duration-200 hover:-translate-y-1 flex flex-col justify-between group"
                >
                  <div className="space-y-3">
                    <div className="flex items-center justify-between">
                      <span className="text-xs font-bold tracking-wider text-indigo-400">0{idx + 1}</span>
                      <Icon className="w-5 h-5 text-gray-400 group-hover:text-indigo-400 transition-colors" />
                    </div>
                    <h3 className="text-base font-semibold text-white tracking-wide">{step.title}</h3>
                    <p className="text-xs text-gray-400 leading-relaxed">{step.desc}</p>
                  </div>
                </div>
              );
            })}
          </div>
        </section>

        {/* Target Audience & Positioning */}
        <section className="bg-slate-900/40 border border-slate-800/80 rounded-2xl p-8 space-y-6">
          <div className="flex items-center space-x-3 border-b border-slate-800/80 pb-4">
            <Users className="w-6 h-6 text-indigo-400" />
            <div>
              <h2 className="text-xl font-bold text-white">Designed for Every Serious Learner</h2>
              <p className="text-xs text-gray-400">Pure productivity & accountability — zero distraction</p>
            </div>
          </div>

          <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-6">
            {targetAudiences.map((aud) => (
              <div key={aud.label} className="space-y-2 bg-slate-900/60 border border-slate-800/60 p-4 rounded-lg">
                <div className="flex items-center space-x-2">
                  <ArrowRight className="w-4 h-4 text-indigo-400" />
                  <h4 className="text-sm font-semibold text-gray-200">{aud.label}</h4>
                </div>
                <p className="text-xs text-gray-400 leading-relaxed">{aud.desc}</p>
              </div>
            ))}
          </div>
        </section>

        {/* System Integration Health Status Card */}
        <section className="bg-gradient-to-b from-slate-900/90 to-[#0f172a]/90 border border-slate-800 rounded-2xl p-8 space-y-6 shadow-xl">
          <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4 border-b border-slate-800/80 pb-6">
            <div className="flex items-center space-x-4">
              <div className="w-12 h-12 rounded-xl bg-slate-800 border border-slate-700 flex items-center justify-center text-indigo-400">
                <Server className="w-6 h-6" />
              </div>
              <div>
                <h3 className="text-lg font-bold text-white">Backend Integration Status</h3>
                <p className="text-xs text-gray-400">Verifying live Spring Boot REST API connectivity (GET /api/health)</p>
              </div>
            </div>

            <button
              onClick={checkBackendHealth}
              disabled={loading}
              className="inline-flex items-center space-x-2 bg-indigo-600 hover:bg-indigo-500 disabled:opacity-50 text-white text-xs font-semibold px-4 py-2.5 rounded-lg transition-colors cursor-pointer"
            >
              <RefreshCw className={`w-4 h-4 ${loading ? 'animate-spin' : ''}`} />
              <span>Ping Backend Health</span>
            </button>
          </div>

          <div className="grid grid-cols-1 md:grid-cols-3 gap-6">
            {/* Status Metric */}
            <div className="bg-slate-950/60 border border-slate-800/80 p-5 rounded-xl space-y-2">
              <span className="text-xs font-medium text-gray-400">Connection Status</span>
              <div className="flex items-center space-x-3">
                {loading ? (
                  <span className="text-sm text-indigo-400 animate-pulse">Checking...</span>
                ) : health ? (
                  <div className="flex items-center space-x-2 text-emerald-400">
                    <CheckCircle2 className="w-5 h-5" />
                    <span className="text-base font-bold">OPERATIONAL ({health.status})</span>
                  </div>
                ) : (
                  <div className="flex items-center space-x-2 text-rose-400">
                    <AlertCircle className="w-5 h-5" />
                    <span className="text-base font-bold">UNREACHABLE</span>
                  </div>
                )}
              </div>
              {lastChecked && (
                <p className="text-[11px] text-gray-500">Last verified: {lastChecked}</p>
              )}
            </div>

            {/* Service Metric */}
            <div className="bg-slate-950/60 border border-slate-800/80 p-5 rounded-xl space-y-2">
              <span className="text-xs font-medium text-gray-400">Backend Service</span>
              <div className="text-base font-bold text-white">
                {health?.service || 'saathi-backend'}
              </div>
              <p className="text-[11px] text-gray-500">
                Spring Boot 3.4.3 • Spring Security 6 • Java 21
              </p>
            </div>

            {/* Response Payload */}
            <div className="bg-slate-950/60 border border-slate-800/80 p-5 rounded-xl space-y-2">
              <span className="text-xs font-medium text-gray-400">API Endpoint</span>
              <div className="text-xs font-mono bg-slate-900 border border-slate-800 p-2 rounded text-indigo-300 overflow-x-auto">
                GET /api/health
              </div>
              {error && (
                <p className="text-xs text-rose-400 font-mono mt-1">{error}</p>
              )}
            </div>
          </div>

          {health && (
            <div className="bg-slate-950/90 border border-slate-800 p-4 rounded-xl space-y-2">
              <span className="text-xs font-medium text-gray-400">Live JSON Payload</span>
              <pre className="text-xs font-mono text-emerald-400 bg-slate-900/80 p-3 rounded-lg overflow-x-auto">
{JSON.stringify(health, null, 2)}
              </pre>
            </div>
          )}
        </section>
      </main>

      {/* Footer */}
      <footer className="border-t border-slate-800/80 bg-[#0f172a]/60 py-8 text-center text-xs text-gray-400">
        <div className="max-w-7xl mx-auto px-6 space-y-2">
          <p className="font-semibold text-gray-300">Saathi — Study together. Grow together.</p>
          <p className="text-gray-500">
            Frontend: Next.js + TypeScript + Tailwind CSS | Backend: Java 21 + Spring Boot + Spring Security | Database: PostgreSQL 16
          </p>
        </div>
      </footer>
    </div>
  );
}
