import React, { useEffect, useState } from "react";
import toast from "react-hot-toast";
import { useSelector } from "react-redux";
import api, { extractErrorMessage } from "../../../api/api";
import Loader from "../../shared/Loader";
import ErrorPage from "../../shared/ErrorPage";

const AdminUsers = () => {
  const { user: currentUser } = useSelector((state) => state.auth);
  const [users, setUsers] = useState([]);
  const [meta, setMeta] = useState({ page: 1, pageSize: 25, totalItems: 0, totalPages: 0 });
  const [page, setPage] = useState(1);
  const [loading, setLoading] = useState(false);
  const [togglingId, setTogglingId] = useState(null);
  const [errorMessage, setErrorMessage] = useState(null);

  const loadUsers = async (targetPage = page) => {
    try {
      setLoading(true);
      const { data } = await api.get(`/v1/admin/users?page=${targetPage}&pageSize=25`);
      setUsers(data?.data || []);
      setMeta(data?.meta || { page: 1, pageSize: 25, totalItems: 0, totalPages: 0 });
      setErrorMessage(null);
    } catch (e) {
      setErrorMessage(extractErrorMessage(e, "Failed to load users"));
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadUsers(page);
  }, [page]);

  const handleToggle = async (u) => {
    try {
      setTogglingId(u.userId);
      await api.patch(`/v1/admin/users/${u.userId}/status`, { active: !u.active });
      toast.success(`User ${u.username} ${!u.active ? "activated" : "deactivated"}`);
      await loadUsers(page);
    } catch (e) {
      toast.error(extractErrorMessage(e, "Failed to update user status"));
    } finally {
      setTogglingId(null);
    }
  };

  if (loading) return <Loader />;
  if (errorMessage) return <ErrorPage message={errorMessage} />;

  return (
    <div className="space-y-5">
      <div className="bg-white p-5 rounded-xl border border-slate-200 shadow-xs flex flex-wrap items-center justify-between gap-3">
        <div>
          <h1 className="text-2xl font-bold text-slate-900">User Accounts</h1>
          <p className="text-xs text-slate-500 mt-0.5">
            Buyers, C2C Sellers, and Administrators ({meta.totalItems} total accounts)
          </p>
        </div>
      </div>

      <div className="bg-white border border-slate-200 rounded-xl shadow-xs overflow-x-auto">
        <table className="w-full text-sm text-left">
          <thead className="bg-slate-50 border-b border-slate-200 text-xs uppercase text-slate-600">
            <tr>
              <th className="py-3 px-4">Public ID</th>
              <th className="py-3 px-4">Username / Name</th>
              <th className="py-3 px-4">Email</th>
              <th className="py-3 px-4">Role</th>
              <th className="py-3 px-4">Store</th>
              <th className="py-3 px-4">Status</th>
              <th className="py-3 px-4 text-right">Action</th>
            </tr>
          </thead>
          <tbody className="divide-y divide-slate-200">
            {users.map((u) => {
              const isSelf = Number(currentUser?.id) === Number(u.userId);
              return (
                <tr key={u.userId} className="hover:bg-slate-50/60">
                  <td className="py-3 px-4 font-mono text-xs text-slate-600">{u.publicId}</td>
                  <td className="py-3 px-4">
                    <div className="font-semibold text-slate-900">{u.username}</div>
                    <div className="text-xs text-slate-500">{u.fullName || "-"}</div>
                  </td>
                  <td className="py-3 px-4 text-xs text-slate-700">{u.email}</td>
                  <td className="py-3 px-4">
                    <span className="text-xs font-mono bg-slate-100 px-2 py-0.5 rounded text-slate-800">
                      {(u.roles || []).join(", ")}
                    </span>
                  </td>
                  <td className="py-3 px-4 text-xs text-slate-700">
                    {u.storeName ? `${u.storeName} (${u.storeId})` : "-"}
                  </td>
                  <td className="py-3 px-4">
                    <span
                      className={`px-2 py-0.5 rounded-full text-xs font-semibold ${
                        u.active ? "bg-emerald-100 text-emerald-800" : "bg-rose-100 text-rose-800"
                      }`}
                    >
                      {u.active ? "Active" : "Disabled"}
                    </span>
                  </td>
                  <td className="py-3 px-4 text-right">
                    <button
                      type="button"
                      disabled={isSelf || togglingId === u.userId}
                      onClick={() => handleToggle(u)}
                      title={isSelf ? "Cannot deactivate your own admin account" : ""}
                      className={`px-3 py-1 rounded text-xs font-semibold cursor-pointer disabled:opacity-40 ${
                        u.active
                          ? "bg-rose-600 hover:bg-rose-700 text-white"
                          : "bg-emerald-600 hover:bg-emerald-700 text-white"
                      }`}
                    >
                      {isSelf ? "Current Admin" : u.active ? "Deactivate" : "Activate"}
                    </button>
                  </td>
                </tr>
              );
            })}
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

export default AdminUsers;
