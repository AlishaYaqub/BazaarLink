import React, { useRef, useState } from "react";
import { FaCloudUploadAlt } from "react-icons/fa";
import toast from "react-hot-toast";
import { useDispatch, useSelector } from "react-redux";
import Spinners from "../../shared/Spinners";
import { updateProductImageFromDashboard } from "../../../store/actions";
import { getEffectiveRole } from "../../../utils/role";

const ALLOWED_TYPES = ["image/jpeg", "image/jpg", "image/png", "image/webp", "image/svg+xml"];

const ImageUploadForm = ({ setOpen, product }) => {
  const [loader, setLoader] = useState(false);
  const fileInputRef = useRef();
  const [previewImage, setPreviewImage] = useState(null);
  const [selectedFile, setSelectedFile] = useState(null);
  const dispatch = useDispatch();

  const { user } = useSelector((state) => state.auth);
  const isAdmin = getEffectiveRole(user) === "ADMIN";

  const onHandleImageChange = (e) => {
    const file = e.target.files[0];
    if (file && ALLOWED_TYPES.includes(file.type)) {
      const reader = new FileReader();
      reader.onloadend = () => {
        setPreviewImage(reader.result);
      };
      reader.readAsDataURL(file);
      setSelectedFile(file);
    } else {
      toast.error("Please select a valid image file (.jpg, .png, .webp, .svg)");
      setPreviewImage(null);
      setSelectedFile(null);
    }
  };

  const addNewImageHandler = async (event) => {
    event.preventDefault();
    if (!selectedFile) {
      toast.error("Please select an image before saving.");
      return;
    }

    const formData = new FormData();
    formData.append("image", selectedFile);

    dispatch(
      updateProductImageFromDashboard(
        formData,
        product.id,
        toast,
        setLoader,
        setOpen,
        isAdmin
      )
    );
  };

  const handleClearImage = () => {
    setPreviewImage(null);
    setSelectedFile(null);
    if (fileInputRef.current) fileInputRef.current.value = null;
  };

  return (
    <div className="py-5">
      <form className="space-y-5" onSubmit={addNewImageHandler}>
        <div className="flex flex-col gap-4 w-full">
          <label className="flex items-center gap-2 cursor-pointer text-[#0F766E] border border-dashed border-[#0F766E] rounded-lg p-6 w-full justify-center hover:bg-teal-50/40">
            <FaCloudUploadAlt size={24} />
            <span className="text-sm font-semibold">Select Product Image (.jpg, .png, .webp)</span>
            <input
              type="file"
              ref={fileInputRef}
              onChange={onHandleImageChange}
              className="hidden"
              accept=".jpeg,.jpg,.png,.webp,.svg"
            />
          </label>

          {previewImage && (
            <div className="space-y-2">
              <img
                src={previewImage}
                alt="Image Preview"
                className="h-56 w-auto rounded-lg border border-slate-200 object-contain"
              />
              <button
                type="button"
                onClick={handleClearImage}
                className="bg-rose-600 hover:bg-rose-700 text-white px-3 py-1 rounded text-xs font-medium cursor-pointer"
              >
                Clear Selected Image
              </button>
            </div>
          )}
        </div>

        <div className="flex w-full justify-between items-center pt-4 border-t border-slate-200">
          <button
            disabled={loader}
            type="button"
            onClick={() => setOpen(false)}
            className="border border-slate-300 text-slate-700 py-2 px-4 rounded-md text-sm font-medium cursor-pointer"
          >
            Cancel
          </button>

          <button
            disabled={loader}
            type="submit"
            className="bg-[#0F2942] hover:bg-slate-800 text-white py-2 px-5 rounded-md text-sm font-semibold cursor-pointer disabled:opacity-60"
          >
            {loader ? (
              <div className="flex gap-2 items-center">
                <Spinners /> Uploading...
              </div>
            ) : (
              "Upload Image"
            )}
          </button>
        </div>
      </form>
    </div>
  );
};

export default ImageUploadForm;
