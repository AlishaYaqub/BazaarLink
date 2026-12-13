import React, { useState } from "react";
import { useForm } from "react-hook-form";
import { FaUserPlus } from "react-icons/fa";
import { Link, useNavigate } from "react-router-dom";
import InputField from "../shared/InputField";
import { useDispatch } from "react-redux";
import { registerNewUser } from "../../store/actions";
import toast from "react-hot-toast";
import Spinners from "../shared/Spinners";

const Register = () => {
  const navigate = useNavigate();
  const dispatch = useDispatch();
  const [loader, setLoader] = useState(false);
  const [accountType, setAccountType] = useState("user");

  const {
    register,
    handleSubmit,
    reset,
    formState: { errors },
  } = useForm({ mode: "onTouched" });

  const registerHandler = async (data) => {
    const payload = {
      ...data,
      role: [accountType],
    };
    dispatch(registerNewUser(payload, toast, reset, navigate, setLoader));
  };

  return (
    <div className="min-h-[calc(100vh-140px)] flex justify-center items-center px-4 py-10">
      <form
        onSubmit={handleSubmit(registerHandler)}
        className="sm:w-[480px] w-full bg-white border border-slate-200 shadow-custom py-8 sm:px-8 px-5 rounded-xl"
      >
        <div className="flex flex-col items-center justify-center space-y-2 mb-5">
          <FaUserPlus className="text-[#0F2942] text-4xl" />
          <h1 className="text-slate-900 text-center text-2xl font-bold">
            Create BazaarLink Account
          </h1>
          <p className="text-xs text-slate-500">Join Pakistan's C2C marketplace as a buyer or seller</p>
        </div>

        {/* Account Type Switch */}
        <div className="grid grid-cols-2 gap-2 p-1 bg-slate-100 rounded-lg mb-5">
          <button
            type="button"
            onClick={() => setAccountType("user")}
            className={`py-2 text-xs font-semibold rounded-md transition cursor-pointer ${
              accountType === "user"
                ? "bg-[#0F2942] text-white shadow-xs"
                : "text-slate-600 hover:text-slate-900"
            }`}
          >
            Buyer (Customer)
          </button>
          <button
            type="button"
            onClick={() => setAccountType("seller")}
            className={`py-2 text-xs font-semibold rounded-md transition cursor-pointer ${
              accountType === "seller"
                ? "bg-[#0F766E] text-white shadow-xs"
                : "text-slate-600 hover:text-slate-900"
            }`}
          >
            Individual Seller
          </button>
        </div>

        <div className="flex flex-col gap-3">
          <InputField
            label="Full Name"
            required
            id="fullName"
            type="text"
            message="*Full Name is required"
            placeholder="e.g. Sana Tariq"
            register={register}
            errors={errors}
          />
          <InputField
            label="Username"
            required
            id="username"
            type="text"
            message="*Username is required"
            placeholder="e.g. sana.tariq"
            register={register}
            errors={errors}
          />
          <InputField
            label="Email"
            required
            id="email"
            type="email"
            message="*Email is required"
            placeholder="sana@example.pk"
            register={register}
            errors={errors}
          />
          <InputField
            label="Phone (+92)"
            required
            id="phone"
            type="text"
            message="*Phone number is required"
            placeholder="+923001234567"
            register={register}
            errors={errors}
          />
          <InputField
            label="Password"
            required
            id="password"
            min={6}
            type="password"
            message="*Password (min 6 characters) is required"
            placeholder="Enter a strong password"
            register={register}
            errors={errors}
          />

          {accountType === "seller" && (
            <div className="p-4 rounded-lg bg-teal-50/70 border border-teal-200 space-y-3 mt-1">
              <div className="text-xs font-bold uppercase tracking-wide text-[#0F766E]">
                Seller Store Details
              </div>
              <InputField
                label="Store Name"
                required
                id="storeName"
                type="text"
                message="*Store Name is required"
                placeholder="e.g. Islamabad Gadget Corner"
                register={register}
                errors={errors}
              />
              <div className="grid grid-cols-2 gap-2">
                <InputField
                  label="City"
                  required
                  id="city"
                  type="text"
                  message="*City is required"
                  placeholder="Islamabad"
                  register={register}
                  errors={errors}
                />
                <InputField
                  label="Province"
                  required
                  id="province"
                  type="text"
                  message="*Province is required"
                  placeholder="ICT / Punjab"
                  register={register}
                  errors={errors}
                />
              </div>
            </div>
          )}
        </div>

        <button
          disabled={loader}
          className="bg-[#0F766E] hover:bg-[#0D9488] flex gap-2 items-center justify-center font-semibold text-white w-full py-2.5 rounded-lg transition mt-5 cursor-pointer"
          type="submit"
        >
          {loader ? (
            <>
              <Spinners /> Creating Account...
            </>
          ) : accountType === "seller" ? (
            "Register & Open Seller Store"
          ) : (
            "Register Buyer Account"
          )}
        </button>

        <p className="text-center text-sm text-slate-600 mt-5">
          Already have an account?{" "}
          <Link className="font-semibold text-[#0F766E] hover:underline" to="/login">
            Login
          </Link>
        </p>
      </form>
    </div>
  );
};

export default Register;
