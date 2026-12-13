import React, { useEffect, useState } from "react";
import api, { extractErrorMessage } from "../../../api/api";
import Loader from "../../shared/Loader";
import ErrorPage from "../../shared/ErrorPage";
import { formatDateTime } from "../../../utils/formatPrice";

const AdminAuditLogs = () => {
  const [logs, setLogs] = useState([]);
  const [meta, setMeta] = useState({ page: 1, pageSize: 50, totalItems: 0, totalPages: 0 });
  const [page, setPage] = useState(1);
  const [loading, setLoading] = useState(false);
  const [errorMessage, setErrorMessage] = useState(null);

  useEffect(() => {
    (async () => {
      try {
        setLoading(true);
        const { data } = await api.get(`/v1/admin/audit-logs?page=${page}&pageSize=30`);
        setLogs(data?.data || []);
        setMeta(data?.meta || { page: 1, pageSize: 30, totalItems: 0, totalPages: 0 });
        setErrorMessage(null);
      } catch (e) {
        setErrorMessage(extractErrorMessage(e, "Failed to load audit logs"));
      } finally {
        setLoading(false);
      }
    })();
  }, [page]);

  if (loading) return <Loader />;
  if (errorMessage) return <ErrorPage message={errorMessage} />;

  return (
    <div className="space-y-5">
      <div className="bg-white p-5 rounded-xl border border-slate-200 shadow-xs">
        <h1 className="text-2xl font-bold text-slate-900">Security &amp; Order Audit Logs</h1>
        <p className="text-xs text-slate-500 mt-0.5">
          Immutable log of order creation, stock reservation, webhooks, offers, and moderation events ({meta.totalItems} records)
        </p>
      </div>

      <div className="bg-white border border-slate-200 rounded-xl shadow-xs overflow-x-auto">
        <table className="w-full text-xs text-left">
          <thead className="bg-slate-50 border-b border-slate-200 uppercase text-slate-600">
            <tr>
              <th className="py-3 px-3">Timestamp</th>
              <th className="py-3 px-3">Actor</th>
              <th className="py-3 px-3">Action</th>
              <th className="py-3 px-3">Target</th>
              <th className="py-3 px-3">Outcome</th>
              <th className="py-3 px-3">Details</th>
              <th className="py-3 px-3">Request ID</th>
            </tr>
          </thead>
          <tbody className="divide-y divide-slate-200">
            {logs.map((a) => (
              <tr key={a.id} className="hover:bg-slate-50/60">
                <td className="py-2.5 px-3 text-slate-600 whitespace-nowrap">
                  {formatDateTime(a.createdAt)}
                </td>
                <td className="py-2.5 px-3">
                  <div className="font-semibold text-slate-800">{a.actorUsername || "system"}</div>
                  <div className="text-[11px] text-slate-500">{a.actorRole || "-"}</div>
                </td>
                <td className="py-2.5 px-3 font-mono font-semibold text-[#0F2942]">{a.action}</td>
                <td className="py-2.5 px-3 font-mono text-slate-700">
                  {a.targetType} / {a.targetId}
                </td>
                <td className="py-2.5 px-3">
                  <span
                    className={`px-2 py-0.5 rounded-full font-semibold ${
                      a.outcome === "SUCCESS"
                        ? "bg-emerald-100 text-emerald-800"
                        : "bg-rose-100 text-rose-800"
                    }`}
                  >
                    {a.outcome}
                  </span>
                </td>
                <td className="py-2.5 px-3 text-slate-600 max-w-xs truncate" title={a.details}>
                  {a.details || "-"}
                </td>
                <td className="py-2.5 px-3 font-mono text-[11px] text-slate-400">
                  {a.requestId || "-"}
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>

      {meta.totalPages > 1 && (
        <div className="flex justify-end gap-2">
          <button
            disabled={page <= 1}
            onClick={() => setPage((p) => p - 1)}
            className="px-3 py-1.5 rounded border border-slate-300 text-xs disabled:opacity-40 cursor-pointer"
          >
            Previous
          </button>
          <span className="px-3 py-1.5 text-xs text-slate-600">
            Page {page} of {meta.totalPages}
          </span>
          <button
            disabled={page >= meta.totalPages}
            onClick={() => setPage((p) => p + 1)}
            className="px-3 py-1.5 rounded border border-slate-300 text-xs disabled:opacity-40 cursor-pointer"
          >
            Next
          </button>
        </div>
      )}
    </div>
  );
};

export default AdminAuditLogs;
