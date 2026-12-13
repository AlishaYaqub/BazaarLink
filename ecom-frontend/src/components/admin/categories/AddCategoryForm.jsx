import React, { useEffect } from "react";
import { useForm } from "react-hook-form";
import { useDispatch } from "react-redux";
import toast from "react-hot-toast";

import {
  createCategoryDashboardAction,
  updateCategoryDashboardAction,
} from "../../../store/actions";
import InputField from "../../shared/InputField";

const AddCategoryForm = ({ setOpen, open, category, update = false }) => {
  const dispatch = useDispatch();

  const {
    register,
    handleSubmit,
    reset,
    setValue,
    formState: { errors },
  } = useForm({
    mode: "onTouched",
  });

  const addNewCategoryHandler = (data) => {
    if (!update) {
      //dispatch createCategoryDashboardAction
      dispatch(createCategoryDashboardAction(data, setOpen, reset, toast));
    } else {
      //dispatch updateCategoryDashboardAction
      dispatch(
        updateCategoryDashboardAction(data, setOpen, category.id, reset, toast)
      );
    }
  };
  useEffect(() => {
    if (update && category) {
      setValue("categoryName", category?.categoryName);
    }
  }, [update, category]);

  return (
    <div className="py-5 relative h-full ">
      <form
        className="space-y-4 "
        onSubmit={handleSubmit(addNewCategoryHandler)}
      >
        <div className="flex md:flex-row flex-col gap-4 w-full ">
          <InputField
            label="Category Name"
            required
            id="categoryName"
            type="text"
            message="This field is required*"
            placeholder="Category Name"
            register={register}
            errors={errors}
          />
        </div>

        <div className="flex w-full justify-between items-center pt-4 border-t border-slate-200">
          <button
            disabled={open}
            onClick={() => setOpen(false)}
            type="button"
            className="border border-slate-300 rounded-md text-slate-700 py-2 px-4 text-sm font-medium cursor-pointer"
          >
            Cancel
          </button>
          <button
            disabled={open}
            type="submit"
            className="rounded-md bg-[#0F2942] hover:bg-slate-800 text-white py-2 px-5 text-sm font-semibold cursor-pointer disabled:opacity-60"
          >
            {open ? "Saving..." : update ? "Update Category" : "Save Category"}
          </button>
        </div>
      </form>
    </div>
  );
};

export default AddCategoryForm;