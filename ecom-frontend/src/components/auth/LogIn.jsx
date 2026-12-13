import { useState } from "react";
import { useForm } from "react-hook-form";
import { AiOutlineLogin } from "react-icons/ai";
import { Link, useNavigate } from "react-router-dom";
import InputField from "../shared/InputField";
import { useDispatch } from "react-redux";
import { authenticateSignInUser } from "../../store/actions";
import toast from "react-hot-toast";
import Spinners from "../shared/Spinners";

const DEMO_ACCOUNTS = [
  { label: "Buyer 1 (Ayesha)", username: "cust1", pass: "Cust1@2026" },
  { label: "Buyer 2 (Bilal)", username: "cust2", pass: "Cust2@2026" },
  { label: "Seller A (Lahore)", username: "sellera", pass: "SellerA@2026" },
  { label: "Seller B (Karachi)", username: "sellerb", pass: "SellerB@2026" },
  { label: "Admin", username: "admin1", pass: "Admin@2026" },
];

const LogIn = () => {
  const navigate = useNavigate();
  const dispatch = useDispatch();
  const [loader, setLoader] = useState(false);

  const {
    register,
    handleSubmit,
    setValue,
    reset,
    formState: { errors },
  } = useForm({ mode: "onTouched" });

  const loginHandler = async (data) => {
    dispatch(authenticateSignInUser(data, toast, reset, navigate, setLoader));
  };

  const fillDemo = (acc) => {
    setValue("username", acc.username);
    setValue("password", acc.pass);
  };

  return (
    <div className="min-h-[calc(100vh-140px)] flex flex-col justify-center items-center px-4 py-10">
      <form
        onSubmit={handleSubmit(loginHandler)}
        className="sm:w-[440px] w-full bg-white border border-slate-200 shadow-custom py-8 sm:px-8 px-5 rounded-xl"
      >
        <div className="flex flex-col items-center justify-center space-y-2 mb-5">
          <AiOutlineLogin className="text-[#0F2942] text-4xl" />
          <h1 className="text-slate-900 text-center text-2xl font-bold">
            Sign in to BazaarLink
          </h1>
          <p className="text-xs text-slate-500">Access your buyer, seller, or admin account</p>
        </div>

        <div className="flex flex-col gap-3">
          <InputField
            label="Username"
            required
            id="username"
            type="text"
            message="*Username is required"
            placeholder="Enter your username"
            register={register}
            errors={errors}
          />

          <InputField
            label="Password"
            required
            id="password"
            type="password"
            message="*Password is required"
            placeholder="Enter your password"
            register={register}
            errors={errors}
          />
        </div>

        <button
          disabled={loader}
          className="bg-[#0F766E] hover:bg-[#0D9488] flex gap-2 items-center justify-center font-semibold text-white w-full py-2.5 rounded-lg transition mt-5 cursor-pointer"
          type="submit"
        >
          {loader ? (
            <>
              <Spinners /> Signing in...
            </>
          ) : (
            "Login"
          )}
        </button>

        <p className="text-center text-sm text-slate-600 mt-5">
          New to BazaarLink?{" "}
          <Link className="font-semibold text-[#0F766E] hover:underline" to="/register">
            Create an Account
          </Link>
        </p>

        {/* Demo Quick Fill */}
        <div className="mt-6 pt-4 border-t border-slate-200">
          <div className="text-[11px] font-bold uppercase tracking-wider text-slate-500 mb-2">
            Demo Credentials (Click to Fill)
          </div>
          <div className="flex flex-wrap gap-1.5">
            {DEMO_ACCOUNTS.map((acc) => (
              <button
                key={acc.username}
                type="button"
                onClick={() => fillDemo(acc)}
                className="text-[11px] px-2.5 py-1 rounded border border-slate-300 bg-slate-50 hover:bg-teal-50 hover:border-[#0F766E] text-slate-700 font-medium transition cursor-pointer"
              >
                {acc.label}
              </button>
            ))}
          </div>
        </div>
      </form>
    </div>
  );
};

export default LogIn;
