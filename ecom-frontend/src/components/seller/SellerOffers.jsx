import React, { useEffect, useState } from "react";
import api, { extractErrorMessage } from "../../api/api";
import Loader from "../shared/Loader";
import { formatDateTime, formatPrice } from "../../utils/formatPrice";
import toast from "react-hot-toast";

const SellerOffers = () => {
  const [offers, setOffers] = useState([]);
  const [loading, setLoading] = useState(true);
  const [counterMap, setCounterMap] = useState({});
  const [noteMap, setNoteMap] = useState({});

  const loadOffers = async () => {
    try {
      setLoading(true);
      const { data } = await api.get("/v1/offers/seller");
      setOffers(data?.data || []);
    } catch (err) {
      toast.error(extractErrorMessage(err, "Failed to load store offers"));
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadOffers();
  }, []);

  const handleRespond = async (offerId, action) => {
    try {
      const payload = {
        action,
        counterUnitPrice: action === "COUNTER" ? counterMap[offerId] : undefined,
        sellerNote: noteMap[offerId] || undefined,
      };
      await api.patch(`/v1/offers/${offerId}`, payload);
      toast.success(`Offer ${offerId} updated (${action})`);
      await loadOffers();
    } catch (err) {
      toast.error(extractErrorMessage(err, "Could not update offer"));
    }
  };

  if (loading) return <Loader />;

  return (
    <div className="bg-white border border-slate-200 rounded-xl p-6 shadow-xs space-y-4">
      <div>
        <h1 className="text-2xl font-bold text-slate-900">Incoming Buyer Offers</h1>
        <p className="text-xs text-slate-500">
          Review, accept, counter, or decline C2C price offers for your store listings
        </p>
      </div>

      {offers.length === 0 ? (
        <div className="text-sm text-slate-500 py-8 text-center">No buyer offers received yet.</div>
      ) : (
        <div className="space-y-4">
          {offers.map((o) => {
            const actionable = o.status === "PENDING" || o.status === "COUNTERED";
            return (
              <div key={o.offerId} className="border border-slate-200 rounded-xl p-4 space-y-3">
                <div className="flex flex-wrap items-center justify-between gap-2">
                  <div>
                    <span className="font-mono text-xs text-slate-500 mr-2">{o.offerId}</span>
                    <span className="font-bold text-slate-900 text-sm">{o.productName}</span>
                    <span className="ml-2 text-xs text-slate-500">by @{o.buyerUsername}</span>
                  </div>
                  <span className="px-2.5 py-0.5 rounded-full text-xs font-bold bg-slate-100 text-slate-800">
                    {o.status}
                  </span>
                </div>

                <div className="text-xs text-slate-600">
                  Listed: {formatPrice(o.listedUnitPrice)} · Buyer Offer:{" "}
                  <strong className="text-slate-900">{formatPrice(o.offeredUnitPrice)}</strong> x{o.quantity}
                  {o.counterUnitPrice && (
                    <> · Your Counter: <strong className="text-[#0F766E]">{formatPrice(o.counterUnitPrice)}</strong></>
                  )}
                  <span className="ml-2 text-slate-400">· {formatDateTime(o.createdAt)}</span>
                </div>

                {o.buyerMessage && (
                  <div className="text-xs bg-slate-50 p-2 rounded border border-slate-100 text-slate-700">
                    Buyer message: "{o.buyerMessage}"
                  </div>
                )}

                {actionable && (
                  <div className="flex flex-wrap items-center gap-2 pt-2 border-t border-slate-100">
                    <input
                      type="number"
                      min="1"
                      placeholder="Counter PKR"
                      value={counterMap[o.offerId] || ""}
                      onChange={(e) => setCounterMap((m) => ({ ...m, [o.offerId]: e.target.value }))}
                      className="w-32 border border-slate-300 rounded px-2.5 py-1.5 text-xs"
                    />
                    <input
                      type="text"
                      placeholder="Optional note..."
                      value={noteMap[o.offerId] || ""}
                      onChange={(e) => setNoteMap((m) => ({ ...m, [o.offerId]: e.target.value }))}
                      className="flex-1 min-w-[160px] border border-slate-300 rounded px-2.5 py-1.5 text-xs"
                    />
                    <button
                      type="button"
                      onClick={() => handleRespond(o.offerId, "ACCEPT")}
                      className="bg-[#0F766E] hover:bg-[#0D9488] text-white text-xs font-semibold px-3 py-1.5 rounded cursor-pointer"
                    >
                      Accept
                    </button>
                    <button
                      type="button"
                      onClick={() => handleRespond(o.offerId, "COUNTER")}
                      className="bg-[#0F2942] hover:bg-[#1E3A5F] text-white text-xs font-semibold px-3 py-1.5 rounded cursor-pointer"
                    >
                      Counter
                    </button>
                    <button
                      type="button"
                      onClick={() => handleRespond(o.offerId, "REJECT")}
                      className="border border-rose-300 text-rose-700 hover:bg-rose-50 text-xs font-semibold px-3 py-1.5 rounded cursor-pointer"
                    >
                      Reject
                    </button>
                  </div>
                )}
              </div>
            );
          })}
        </div>
      )}
    </div>
  );
};

export default SellerOffers;
