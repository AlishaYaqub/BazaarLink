import React, { useEffect, useState } from "react";
import api, { extractErrorMessage } from "../../api/api";
import Loader from "../shared/Loader";
import { formatDateTime, formatPrice } from "../../utils/formatPrice";
import toast from "react-hot-toast";
import { useDispatch } from "react-redux";
import { getUserCart } from "../../store/actions";
import { useNavigate } from "react-router-dom";

const BuyerOffers = () => {
  const [offers, setOffers] = useState([]);
  const [loading, setLoading] = useState(true);
  const dispatch = useDispatch();
  const navigate = useNavigate();

  const loadOffers = async () => {
    try {
      setLoading(true);
      const { data } = await api.get("/v1/offers/buyer");
      setOffers(data?.data || []);
    } catch (err) {
      toast.error(extractErrorMessage(err, "Failed to load offers"));
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadOffers();
  }, []);

  const handleAction = async (offerId, action) => {
    try {
      await api.patch(`/v1/offers/${offerId}`, { action });
      toast.success(action === "ACCEPT_COUNTER" ? "Counter-offer accepted & added to cart!" : "Offer cancelled");
      await loadOffers();
      if (action === "ACCEPT_COUNTER") {
        await dispatch(getUserCart());
        navigate("/cart");
      }
    } catch (err) {
      toast.error(extractErrorMessage(err, "Failed to update offer"));
    }
  };

  if (loading) return <Loader />;

  return (
    <div className="rounded-xl border border-slate-200 bg-white p-6 shadow-xs space-y-4">
      <div>
        <h1 className="text-2xl font-bold text-slate-900">My C2C Price Offers</h1>
        <p className="text-xs text-slate-500">
          Listing -&gt; Offer -&gt; Acceptance -&gt; Transaction -&gt; Fulfillment
        </p>
      </div>

      {offers.length === 0 ? (
        <div className="text-sm text-slate-500 py-8 text-center">
          You have not submitted any C2C offers yet. Open any product detail page to send an offer.
        </div>
      ) : (
        <div className="space-y-3">
          {offers.map((o) => (
            <div key={o.offerId} className="border border-slate-200 rounded-xl p-4 flex flex-col sm:flex-row sm:items-center justify-between gap-4">
              <div className="space-y-1">
                <div className="flex items-center gap-2">
                  <span className="font-mono text-xs font-bold text-slate-600">{o.offerId}</span>
                  <span className="font-bold text-slate-900 text-sm">{o.productName}</span>
                  <span className="px-2 py-0.5 rounded-full text-[11px] font-bold bg-slate-100 text-slate-800">
                    {o.status}
                  </span>
                </div>
                <div className="text-xs text-slate-600">
                  Listed: {formatPrice(o.listedUnitPrice)} · Your Offer: <strong>{formatPrice(o.offeredUnitPrice)}</strong> x{o.quantity}
                  {o.counterUnitPrice && (
                    <> · Seller Counter: <strong className="text-[#0F766E]">{formatPrice(o.counterUnitPrice)}</strong></>
                  )}
                </div>
                {o.sellerNote && <div className="text-xs text-slate-500">Seller note: {o.sellerNote}</div>}
                <div className="text-[11px] text-slate-400">{formatDateTime(o.createdAt)}</div>
              </div>

              <div className="flex flex-wrap gap-2">
                {o.status === "COUNTERED" && (
                  <button
                    type="button"
                    onClick={() => handleAction(o.offerId, "ACCEPT_COUNTER")}
                    className="bg-[#0F766E] hover:bg-[#0D9488] text-white text-xs font-semibold px-3 py-2 rounded-lg cursor-pointer"
                  >
                    Accept Counter & Add to Cart
                  </button>
                )}
                {o.status === "ACCEPTED" && (
                  <button
                    type="button"
                    onClick={() => {
                      dispatch(getUserCart());
                      navigate("/cart");
                    }}
                    className="bg-[#0F2942] text-white text-xs font-semibold px-3 py-2 rounded-lg cursor-pointer"
                  >
                    Go to Cart
                  </button>
                )}
                {(o.status === "PENDING" || o.status === "COUNTERED") && (
                  <button
                    type="button"
                    onClick={() => handleAction(o.offerId, "CANCEL")}
                    className="border border-rose-300 text-rose-700 hover:bg-rose-50 text-xs font-semibold px-3 py-2 rounded-lg cursor-pointer"
                  >
                    Cancel Offer
                  </button>
                )}
              </div>
            </div>
          ))}
        </div>
      )}
    </div>
  );
};

export default BuyerOffers;
