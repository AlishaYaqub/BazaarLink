import React, { useEffect, useState } from "react";
import { useDispatch, useSelector } from "react-redux";
import api, { extractErrorMessage } from "../../api/api";
import toast from "react-hot-toast";

const SellerProfile = () => {
  const { user } = useSelector((state) => state.auth);
  const dispatch = useDispatch();

  const [fullName, setFullName] = useState(user?.fullName || "");
  const [phone, setPhone] = useState(user?.phone || "");
  const [storeName, setStoreName] = useState(user?.storeName || "");
  const [city, setCity] = useState("Lahore");
  const [province, setProvince] = useState("Punjab");
  const [saving, setSaving] = useState(false);

  useEffect(() => {
    setFullName(user?.fullName || "");
    setPhone(user?.phone || "");
    setStoreName(user?.storeName || "");
  }, [user]);

  const handleSave = async (e) => {
    e.preventDefault();
    try {
      setSaving(true);
      const { data } = await api.put("/auth/profile", {
        fullName,
        phone,
        storeName,
        city,
        province,
      });
      const updated = { ...user, ...data };
      dispatch({ type: "UPDATE_USER_PROFILE", payload: updated });
      localStorage.setItem("auth", JSON.stringify(updated));
      toast.success("Seller store profile updated");
    } catch (err) {
      toast.error(extractErrorMessage(err, "Failed to update store profile"));
    } finally {
      setSaving(false);
    }
  };

  return (
    <form onSubmit={handleSave} className="max-w-xl bg-white border border-slate-200 rounded-xl p-6 shadow-xs space-y-4">
      <div>
        <h1 className="text-2xl font-bold text-slate-900">Seller Store Profile</h1>
        <p className="text-xs text-slate-500 mt-0.5">
          Store ID: <span className="font-mono font-bold">{user?.storeId}</span> · Username: {user?.username}
        </p>
      </div>

      <div>
        <label className="block text-xs font-semibold text-slate-700 mb-1">Owner Full Name</label>
        <input
          type="text"
          value={fullName}
          onChange={(e) => setFullName(e.target.value)}
          className="w-full border border-slate-300 rounded-lg px-3 py-2 text-sm"
        />
      </div>

      <div>
        <label className="block text-xs font-semibold text-slate-700 mb-1">Contact Phone</label>
        <input
          type="text"
          value={phone}
          onChange={(e) => setPhone(e.target.value)}
          className="w-full border border-slate-300 rounded-lg px-3 py-2 text-sm"
        />
      </div>

      <div>
        <label className="block text-xs font-semibold text-slate-700 mb-1">Store Display Name</label>
        <input
          type="text"
          required
          value={storeName}
          onChange={(e) => setStoreName(e.target.value)}
          className="w-full border border-slate-300 rounded-lg px-3 py-2 text-sm"
        />
      </div>

      <div className="grid grid-cols-2 gap-3">
        <div>
          <label className="block text-xs font-semibold text-slate-700 mb-1">City</label>
          <input
            type="text"
            value={city}
            onChange={(e) => setCity(e.target.value)}
            className="w-full border border-slate-300 rounded-lg px-3 py-2 text-sm"
          />
        </div>
        <div>
          <label className="block text-xs font-semibold text-slate-700 mb-1">Province</label>
          <input
            type="text"
            value={province}
            onChange={(e) => setProvince(e.target.value)}
            className="w-full border border-slate-300 rounded-lg px-3 py-2 text-sm"
          />
        </div>
      </div>

      <button
        type="submit"
        disabled={saving}
        className="bg-[#0F766E] hover:bg-[#0D9488] text-white text-sm font-semibold px-5 py-2.5 rounded-lg cursor-pointer"
      >
        {saving ? "Saving..." : "Save Store Profile"}
      </button>
    </form>
  );
};

export default SellerProfile;
