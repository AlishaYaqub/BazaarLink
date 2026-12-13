import React, { useState } from "react";
import { useDispatch } from "react-redux";
import { useForm } from "react-hook-form";
import toast from "react-hot-toast";
import { addNewDashboardSeller } from "../../../store/actions";
import InputField from "../../shared/InputField";
import Spinners from "../../shared/Spinners";

const AddSellerForm = ({ setOpen }) => {
  const dispatch = useDispatch();
  const [loader, setLoader] = useState(false);

  const {
    register,
    handleSubmit,
    reset,
    formState: { errors },
  } = useForm({
    mode: "onTouched",
  });

  const addSellerHandler = (data) => {
    const sendData = {
      ...data,
      role: ["seller"],
    };

    dispatch(addNewDashboardSeller(sendData, toast, reset, setOpen, setLoader));
  };

  return (
    <div className="py-5">
      <form className="space-y-4" onSubmit={handleSubmit(addSellerHandler)}>
        <div className="grid sm:grid-cols-2 gap-4">
          <InputField
            label="Full Name"
            required
            id="fullName"
            type="text"
            message="*Full name is required"
            placeholder="e.g. Tariq Mahmood"
            register={register}
            errors={errors}
          />
          <InputField
            label="Username"
            required
            id="username"
            type="text"
            message="*Username is required"
            placeholder="e.g. lahore_crafts"
            register={register}
            errors={errors}
          />
          <InputField
            label="Email"
            required
            id="email"
            type="email"
            message="*Email is required"
            placeholder="store@bazaarlink.pk"
            register={register}
            errors={errors}
          />
          <InputField
            label="Pakistani Phone"
            id="phone"
            type="text"
            message=""
            placeholder="+92-300-1234567"
            register={register}
            errors={errors}
          />
          <InputField
            label="Store Name"
            required
            id="storeName"
            type="text"
            message="*Store name is required"
            placeholder="e.g. Multan Heritage Crafts"
            register={register}
            errors={errors}
          />
          <InputField
            label="City"
            id="city"
            type="text"
            message=""
            placeholder="Lahore / Karachi / Islamabad"
            register={register}
            errors={errors}
          />
          <InputField
            label="Province"
            id="province"
            type="text"
            message=""
            placeholder="Punjab / Sindh / KPK"
            register={register}
            errors={errors}
          />
          <InputField
            label="Password"
            required
            id="password"
            min={6}
            type="password"
            message="*Password is required"
            placeholder="Minimum 6 characters"
            register={register}
            errors={errors}
          />
        </div>

        <div className="flex w-full justify-between items-center pt-4 border-t border-slate-200">
          <button
            disabled={loader}
            onClick={() => setOpen(false)}
            type="button"
            className="border border-slate-300 rounded-md text-slate-700 py-2 px-4 text-sm font-medium cursor-pointer"
          >
            Cancel
          </button>
          <button
            disabled={loader}
            type="submit"
            className="rounded-md bg-[#0F2942] hover:bg-slate-800 text-white py-2 px-5 text-sm font-semibold cursor-pointer disabled:opacity-60"
          >
            {loader ? (
              <div className="flex gap-2 items-center">
                <Spinners /> Creating...
              </div>
            ) : (
              "Create Seller & Store"
            )}
          </button>
        </div>
      </form>
    </div>
  );
};

export default AddSellerForm;
