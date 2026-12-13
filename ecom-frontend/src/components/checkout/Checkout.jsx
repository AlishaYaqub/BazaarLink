import { Button, Step, StepLabel, Stepper } from "@mui/material";
import React, { useEffect, useRef, useState } from "react";
import AddressInfo from "./AddressInfo";
import { useDispatch, useSelector } from "react-redux";
import { clearCheckoutAddress, getUserAddresses } from "../../store/actions";
import toast from "react-hot-toast";
import Skeleton from "../shared/Skeleton";
import ErrorPage from "../shared/ErrorPage";
import PaymentMethod from "./PaymentMethod";
import OrderSummary from "./OrderSummary";
import SandboxCardPayment from "./SandboxCardPayment";
import api, { extractErrorMessage } from "../../api/api";
import { useNavigate } from "react-router-dom";
import { FaCheckCircle } from "react-icons/fa";

const Checkout = () => {
  const [activeStep, setActiveStep] = useState(0);
  const [placingOrder, setPlacingOrder] = useState(false);
  const [placedOrder, setPlacedOrder] = useState(null);
  const idempotencyKeyRef = useRef(
    typeof crypto !== "undefined" && crypto.randomUUID
      ? crypto.randomUUID()
      : `key-${Date.now()}-${Math.random().toString(36).slice(2, 10)}`
  );

  const dispatch = useDispatch();
  const navigate = useNavigate();
  const { isLoading, errorMessage } = useSelector((state) => state.errors);
  const { cart, totalPrice } = useSelector((state) => state.carts);
  const { address, selectedUserCheckoutAddress } = useSelector((state) => state.auth);
  const { paymentMethod } = useSelector((state) => state.payment);

  const steps = ["Delivery Address", "Payment Method", "Order Summary", "Payment"];

  useEffect(() => {
    dispatch(getUserAddresses());
  }, [dispatch]);

  const handleBack = () => {
    setActiveStep((prev) => Math.max(0, prev - 1));
  };

  const handleNext = () => {
    if (activeStep === 0 && !selectedUserCheckoutAddress?.publicId) {
      toast.error("Please select or add a delivery address first.");
      return;
    }
    if (activeStep === 1 && (!selectedUserCheckoutAddress?.publicId || !paymentMethod)) {
      toast.error("Please select a payment method.");
      return;
    }
    if (activeStep === 1 && (!cart || cart.length === 0)) {
      toast.error("Your cart is empty.");
      return;
    }
    setActiveStep((prev) => prev + 1);
  };

  const handlePlaceOrder = async () => {
    if (!selectedUserCheckoutAddress?.publicId) {
      toast.error("Missing saved delivery address.");
      return;
    }
    try {
      setPlacingOrder(true);
      const { data } = await api.post(
        "/v1/orders",
        {
          addressId: selectedUserCheckoutAddress.publicId,
          paymentMethod: paymentMethod || "COD",
        },
        {
          headers: {
            "Idempotency-Key": idempotencyKeyRef.current,
          },
        }
      );

      const order = data?.data;
      setPlacedOrder(order);
      dispatch({ type: "CLEAR_CART" });
      localStorage.removeItem("cartItems");
      dispatch(clearCheckoutAddress());
      toast.success(`Order ${order.orderId} created (${order.status})`);
      setActiveStep(3);
    } catch (err) {
      toast.error(extractErrorMessage(err, "Order placement failed"));
    } finally {
      setPlacingOrder(false);
    }
  };

  return (
    <div className="max-w-6xl mx-auto px-4 py-10 min-h-[calc(100vh-140px)] pb-28">
      <Stepper activeStep={activeStep} alternativeLabel>
        {steps.map((label) => (
          <Step key={label}>
            <StepLabel>{label}</StepLabel>
          </Step>
        ))}
      </Stepper>

      {isLoading ? (
        <div className="lg:w-[80%] mx-auto py-8">
          <Skeleton />
        </div>
      ) : (
        <div className="mt-6">
          {activeStep === 0 && <AddressInfo address={address} />}
          {activeStep === 1 && <PaymentMethod />}
          {activeStep === 2 && (
            <OrderSummary
              totalPrice={totalPrice}
              cart={cart}
              address={selectedUserCheckoutAddress}
              paymentMethod={paymentMethod}
            />
          )}
          {activeStep === 3 && placedOrder && (
            placedOrder.payment?.method === "CARD" ? (
              <SandboxCardPayment order={placedOrder} />
            ) : (
              <div className="max-w-lg mx-auto bg-white border border-emerald-200 rounded-2xl p-8 text-center shadow-xs space-y-4 mt-8">
                <FaCheckCircle className="text-emerald-600 text-5xl mx-auto" />
                <h2 className="text-2xl font-bold text-slate-900">COD Order Placed!</h2>
                <p className="text-sm text-slate-600">
                  Order <span className="font-mono font-bold">{placedOrder.orderId}</span> is{" "}
                  <strong>{placedOrder.status}</strong>. Pay{" "}
                  <strong>PKR {placedOrder.totalAmount}</strong> on delivery.
                </p>
                <div className="flex justify-center gap-3 pt-2">
                  <button
                    type="button"
                    onClick={() => navigate(`/profile/orders/${placedOrder.orderId}`)}
                    className="bg-[#0F766E] hover:bg-[#0D9488] text-white font-semibold px-5 py-2.5 rounded-lg text-sm cursor-pointer"
                  >
                    View Order Details
                  </button>
                  <button
                    type="button"
                    onClick={() => navigate("/products")}
                    className="border border-slate-300 text-slate-700 font-semibold px-5 py-2.5 rounded-lg text-sm cursor-pointer"
                  >
                    Continue Shopping
                  </button>
                </div>
              </div>
            )
          )}
        </div>
      )}

      {activeStep < 3 && (
        <div
          className="flex justify-between items-center px-6 fixed z-30 h-20 bottom-0 bg-white left-0 w-full border-t border-slate-200"
          style={{ boxShadow: "0 -2px 8px rgba(15, 41, 66, 0.08)" }}
        >
          <Button variant="outlined" disabled={activeStep === 0 || placingOrder} onClick={handleBack}>
            Back
          </Button>

          {activeStep < 2 ? (
            <button
              type="button"
              disabled={
                Boolean(errorMessage) ||
                (activeStep === 0 && !selectedUserCheckoutAddress?.publicId) ||
                (activeStep === 1 && (!selectedUserCheckoutAddress?.publicId || !paymentMethod))
              }
              className="bg-[#0F766E] hover:bg-[#0D9488] disabled:opacity-50 font-semibold px-6 h-10 rounded-lg text-white cursor-pointer"
              onClick={handleNext}
            >
              Proceed
            </button>
          ) : (
            <button
              type="button"
              disabled={placingOrder}
              className="bg-[#0F2942] hover:bg-[#1E3A5F] disabled:opacity-50 font-semibold px-6 h-10 rounded-lg text-white cursor-pointer"
              onClick={handlePlaceOrder}
            >
              {placingOrder
                ? "Placing Order..."
                : paymentMethod === "CARD"
                ? "Create Order & Pay by Card"
                : "Confirm Cash on Delivery Order"}
            </button>
          )}
        </div>
      )}

      {errorMessage && <ErrorPage message={errorMessage} />}
    </div>
  );
};

export default Checkout;
