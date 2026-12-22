import { useEffect, useState } from "react";
import { Download, FileCheck2, Loader2, RefreshCw } from "lucide-react";
import toast from "react-hot-toast";
import { API_BASE_URL } from "../../services/api";
import { generateAcceptanceLetter, getMyDocuments, regenerateAcceptanceLetter } from "../../services/enrollmentService";

function AcceptanceLetterCta() {
    const userId = localStorage.getItem("userId");
    const [document, setDocument] = useState(null);
    const [loading, setLoading] = useState(true);
    const [working, setWorking] = useState(false);
    const download = path => window.open(`${API_BASE_URL}${path.replace(/^\/api/, "")}`, "_blank", "noopener,noreferrer");
    const load = () => getMyDocuments(userId).then(r => setDocument(r.data?.find(item => item.type === "ACCEPTANCE_LETTER") || null)).catch(() => {}).finally(() => setLoading(false));
    useEffect(() => { load(); }, []);
    const generate = async regenerate => {
        setWorking(true);
        try {
            const response = await (regenerate ? regenerateAcceptanceLetter(userId) : generateAcceptanceLetter(userId));
            toast.success(regenerate ? "Acceptance letter regenerated" : "Acceptance letter generated");
            if (response.data?.downloadUrl) download(response.data.downloadUrl);
            load();
        } catch (e) { toast.error(e.response?.data?.message || "Could not prepare the acceptance letter"); }
        finally { setWorking(false); }
    };
    return <section className="rounded-2xl border border-teal-200 bg-gradient-to-r from-teal-50 to-cyan-50 p-5 shadow-sm sm:p-6"><div className="flex flex-col gap-4 sm:flex-row sm:items-center sm:justify-between"><div className="flex items-start gap-3"><div className="grid h-11 w-11 shrink-0 place-items-center rounded-xl bg-teal-700 text-white"><FileCheck2 size={22} /></div><div><p className="text-xs font-black uppercase tracking-[0.16em] text-teal-700">Your official document</p><h2 className="mt-1 text-lg font-black text-slate-950">Acceptance letter</h2><p className="mt-1 text-sm text-slate-600">Download your letter or regenerate it with the latest CR IT Solutions and Services letterhead.</p></div></div>{loading ? <Loader2 className="animate-spin text-teal-700" size={20} /> : <div className="flex flex-wrap gap-2">{document?.downloadUrl && <button onClick={() => download(document.downloadUrl)} className="inline-flex items-center gap-2 rounded-xl bg-slate-950 px-4 py-2.5 text-sm font-bold text-white"><Download size={16} />Download letter</button>}<button onClick={() => generate(Boolean(document))} disabled={working} className="inline-flex items-center gap-2 rounded-xl border border-teal-700 bg-white px-4 py-2.5 text-sm font-bold text-teal-800 disabled:opacity-50"><RefreshCw size={16} className={working ? "animate-spin" : ""} />{working ? "Preparing..." : document ? "Regenerate letter" : "Generate letter"}</button></div>}</div></section>;
}

export default AcceptanceLetterCta;
