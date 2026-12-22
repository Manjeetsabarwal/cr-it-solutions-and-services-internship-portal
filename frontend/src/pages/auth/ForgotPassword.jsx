import { useState } from "react";
import { Link, useNavigate } from "react-router-dom";
import { ArrowLeft, KeyRound, Mail, Phone } from "lucide-react";
import api from "../../services/api";

function ForgotPassword() {
    const navigate = useNavigate();
    const [form, setForm] = useState({ email: "", phone: "", rollNumber: "", universityRollNumber: "", newPassword: "", confirmPassword: "" });
    const [loading, setLoading] = useState(false);
    const [message, setMessage] = useState("");
    const [error, setError] = useState("");
    const change = e => { setForm(current => ({ ...current, [e.target.name]: e.target.value })); setError(""); setMessage(""); };
    const submit = async e => {
        e.preventDefault();
        if (!form.email && !form.phone) return setError("Enter your email or phone number.");
        if (!form.phone && !form.rollNumber && !form.universityRollNumber) return setError("Enter phone number or a college/university roll number.");
        if (form.newPassword.length < 8) return setError("New password must be at least 8 characters.");
        if (form.newPassword !== form.confirmPassword) return setError("Passwords do not match.");
        setLoading(true);
        try {
            const response = await api.post("/auth/reset-student-password", {
                email: form.email,
                phone: form.phone,
                rollNumber: form.rollNumber,
                universityRollNumber: form.universityRollNumber,
                newPassword: form.newPassword,
            });
            setMessage(response.data || "Password reset successfully. You can now sign in.");
            setTimeout(() => navigate("/login"), 1400);
        } catch (e) { setError(e.response?.data?.message || e.response?.data || "The details do not match any student account."); }
        finally { setLoading(false); }
    };
    const input = "mt-1.5 w-full rounded-xl border border-slate-200 bg-white px-3.5 py-3 text-sm text-slate-900 outline-none focus:border-teal-600 focus:ring-4 focus:ring-teal-50";
    return <div className="min-h-screen bg-slate-50 px-4 py-10 text-slate-900"><div className="mx-auto max-w-lg"><div className="mb-7 text-center"><img src="/crit-logo.png" alt="CR IT Solutions and Services" className="mx-auto h-14 w-auto max-w-[20rem] object-contain" /><h1 className="mt-6 text-3xl font-black">Recover student password</h1><p className="mt-2 text-sm text-slate-500">Use email + phone, or email/phone + your college or university roll number.</p></div><form onSubmit={submit} className="rounded-3xl border border-slate-200 bg-white p-6 shadow-sm sm:p-8">{error && <div className="mb-5 rounded-xl border border-red-200 bg-red-50 px-4 py-3 text-sm text-red-700">{error}</div>}{message && <div className="mb-5 rounded-xl border border-emerald-200 bg-emerald-50 px-4 py-3 text-sm text-emerald-700">{message}</div>}<div className="grid gap-4 sm:grid-cols-2"><label className="text-xs font-bold text-slate-600"><span className="flex items-center gap-2"><Mail size={14} />Email address</span><input name="email" type="email" value={form.email} onChange={change} className={input} placeholder="student@example.com" /></label><label className="text-xs font-bold text-slate-600"><span className="flex items-center gap-2"><Phone size={14} />Phone number</span><input name="phone" type="tel" value={form.phone} onChange={change} className={input} placeholder="9876543210" /></label><label className="text-xs font-bold text-slate-600">College roll number<input name="rollNumber" value={form.rollNumber} onChange={change} className={input} /></label><label className="text-xs font-bold text-slate-600">University roll number<input name="universityRollNumber" value={form.universityRollNumber} onChange={change} className={input} /></label></div><div className="my-5 border-t border-slate-100 pt-5"><label className="text-xs font-bold text-slate-600">New password<input name="newPassword" type="password" required value={form.newPassword} onChange={change} className={input} placeholder="At least 8 characters" /></label><label className="mt-4 block text-xs font-bold text-slate-600">Confirm new password<input name="confirmPassword" type="password" required value={form.confirmPassword} onChange={change} className={input} /></label></div><button disabled={loading} className="flex w-full items-center justify-center gap-2 rounded-xl bg-slate-950 px-4 py-3 text-sm font-bold text-white disabled:opacity-50"><KeyRound size={16} />{loading ? "Resetting password..." : "Reset password"}</button><Link to="/login" className="mt-5 flex items-center justify-center gap-2 text-sm font-bold text-teal-700"><ArrowLeft size={15} />Back to student login</Link></form></div></div>;
}

export default ForgotPassword;
