import React, { useEffect, useState } from "react";
import api, { extractErrorMessage } from "../../api/api";
import { formatDateTime, formatPrice } from "../../utils/formatPrice";
import toast from "react-hot-toast";
import { FaCheckCircle, FaExclamationTriangle, FaLock, FaTimesCircle } from "react-icons/fa";
import { Link } from "react-router-dom";

const SandboxCardPayment = ({ order, onPaymentUpdated }) => {
  const [session, setSession] = useState(null);
  const [loading, setLoading] = useState(false);
  const [simulating, setSimulating] = useState(false);
  const [errorMsg, setErrorMsg] = useState(null);
  const [paymentResult, setPaymentResult] = useState(null);

  const initiateSession = async () => {
    try {
      setLoading(true);
      setErrorMsg(null);
      // E-06 strictly takes NO request body and uses server-stored total
      const { data } = await api.post(`/v1/orders/${order.orderId}/payment`);
      setSession(data?.data);
    } catch (err) {
      const msg = extractErrorMessage(err, "Unable to initiate card payment.");
      setErrorMsg(msg);
      toast.error(msg);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    if (order?.orderId) {
      initiateSession();
    }
  }, [order?.orderId]);

  const simulateOutcome = async (outcome) => {
    if (!session?.clientSecret) return;
    try {
      setSimulating(true);
      setErrorMsg(null);
      await api.post("/v1/sandbox/simulate-payment", {
        orderId: order.orderId,
        clientSecret: session.clientSecret,
        outcome,
      });

      const { data: statusRes } = await api.get(`/v1/orders/${order.orderId}/payment`);
      setPaymentResult(statusRes?.data);
      if (statusRes?.data?.status === "SUCCEEDED") {
        toast.success("Sandbox card payment succeeded! Order is now PLACED.");
      } else {
        toast.error("Sandbox card payment failed. You can retry before expiry.");
      }
      if (onPaymentUpdated) {
        onPaymentUpdated(statusRes?.data);
      }
    } catch (err) {
      const msg = extractErrorMessage(err, "Payment simulation failed.");
      setErrorMsg(msg);
      toast.error(msg);
    } finally {
      setSimulating(false);
    }
  };

  if (paymentResult?.status === "SUCCEEDED") {
    return (
      <div className="max-w-lg mx-auto bg-white border border-emerald-200 rounded-2xl p-8 text-center shadow-xs space-y-4">
        <FaCheckCircle className="text-emerald-600 text-5xl mx-auto" />
        <h2 className="text-2xl font-bold text-slate-900">Sandbox Payment Confirmed</h2>
        <p className="text-sm text-slate-600">
          Order <span className="font-mono font-bold">{order.orderId}</span> is now <strong>PLACED</strong>{" "}
          for <strong>{formatPrice(paymentResult.amount)}</strong>.
        </p>
        <div className="pt-2">
          <Link
            to={`/profile/orders/${order.orderId}`}
            className="inline-block bg-[#0F766E] hover:bg-[#0D9488] text-white font-semibold px-6 py-2.5 rounded-lg text-sm transition"
          >
            View Order & Track Items
          </Link>
        </div>
      </div>
    );
  }

  return (
    <div className="max-w-lg mx-auto bg-white border border-slate-200 rounded-2xl p-6 shadow-xs space-y-5">
      <div className="p-3 rounded-lg bg-amber-50 border border-amber-200 text-amber-900 text-xs flex items-start gap-2">
        <FaExclamationTriangle className="text-amber-600 mt-0.5 shrink-0" />
        <div>
          <strong>SANDBOX / TEST PAYMENT MODE:</strong> This is a simulated Pakistani card gateway
          (Safepay/HMAC-SHA256 webhook architecture). No real bank transaction is processed.
        </div>
      </div>

      <div className="space-y-1">
        <div className="text-xs uppercase tracking-wider font-semibold text-slate-500">
          Server-Verified Payment Amount
        </div>
        <div className="text-3xl font-extrabold text-slate-900">
          {formatPrice(session?.amount || order?.totalAmount)}
        </div>
        <div className="text-xs text-slate-600">
          Order <span className="font-mono font-semibold">{order?.orderId}</span> ·{" "}
          {session?.expiresAt && <>Window expires: {formatDateTime(session.expiresAt)}</>}
        </div>
      </div>

      {errorMsg && (
        <div className="p-3 rounded-lg bg-rose-50 border border-rose-200 text-rose-700 text-xs">
          {errorMsg}
        </div>
      )}

      {paymentResult?.status === "FAILED" && (
        <div className="p-4 rounded-lg bg-rose-50 border border-rose-200 space-y-2">
          <div className="flex items-center gap-2 text-rose-800 font-bold text-sm">
            <FaTimesCircle /> Payment Attempt Failed
          </div>
          <p className="text-xs text-rose-700">
            Your order remains in <strong>PENDING_PAYMENT</strong>. You can re-initiate and retry
            payment before the 30-minute window expires.
          </p>
          <button
            type="button"
            onClick={initiateSession}
            className="bg-[#0F2942] text-white text-xs font-semibold px-4 py-2 rounded-md cursor-pointer"
          >
            Retry Card Payment
          </button>
        </div>
      )}

      {loading ? (
        <div className="text-sm text-slate-500 py-4 text-center">Creating sandbox payment session...</div>
      ) : (
        session &&
        paymentResult?.status !== "FAILED" && (
          <div className="space-y-4 pt-2 border-t border-slate-100">
            <div className="text-xs text-slate-500 font-mono break-all bg-slate-50 p-2.5 rounded border border-slate-200">
              Session Token: {session.clientSecret}
            </div>

            <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
              <button
                type="button"
                disabled={simulating}
                onClick={() => simulateOutcome("SUCCEEDED")}
                className="bg-[#0F766E] hover:bg-[#0D9488] text-white font-semibold py-2.5 px-4 rounded-lg text-sm flex items-center justify-center gap-2 transition cursor-pointer"
              >
                <FaLock />
                {simulating ? "Processing..." : "Simulate Success"}
              </button>

              <button
                type="button"
                disabled={simulating}
                onClick={() => simulateOutcome("FAILED")}
                className="bg-rose-600 hover:bg-rose-700 text-white font-semibold py-2.5 px-4 rounded-lg text-sm flex items-center justify-center gap-2 transition cursor-pointer"
              >
                Simulate Failure
              </button>
            </div>
          </div>
        )
      )}
    </div>
  );
};

export default SandboxCardPayment;
