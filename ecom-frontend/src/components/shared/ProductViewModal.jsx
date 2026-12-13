import { Dialog, DialogBackdrop, DialogPanel, DialogTitle } from "@headlessui/react";
import { Divider } from "@mui/material";
import Status from "./Status";
import { MdClose, MdDone } from "react-icons/md";
import { formatPrice } from "../../utils/formatPrice";
import { resolveImageUrl } from "../../api/api";

function ProductViewModal({ open, setOpen, product, isAvailable }) {
  const { productName, image, description, quantity, price, specialPrice, condition, storeName, storeCity } =
    product || {};
  const available = isAvailable ?? Number(quantity) > 0;

  return (
    <Dialog open={Boolean(open)} as="div" className="relative z-50" onClose={() => setOpen(false)}>
      <DialogBackdrop className="fixed inset-0 bg-slate-900/60 transition-opacity" />
      <div className="fixed inset-0 z-50 w-screen overflow-y-auto">
        <div className="flex min-h-full items-center justify-center p-4">
          <DialogPanel className="relative transform overflow-hidden rounded-xl bg-white shadow-xl md:max-w-[620px] w-full border border-slate-200">
            {image && (
              <div className="flex justify-center aspect-3/2 bg-slate-100">
                <img src={resolveImageUrl(image)} alt={productName} className="w-full h-full object-cover" />
              </div>
            )}

            <div className="px-6 pt-6 pb-4">
              <DialogTitle as="h2" className="text-2xl font-bold text-slate-900 mb-3">
                {productName}
              </DialogTitle>

              <div className="flex items-center justify-between gap-2 pb-3">
                <div className="flex items-center gap-3">
                  {specialPrice && Number(specialPrice) < Number(price) ? (
                    <>
                      <span className="text-slate-400 line-through text-sm">{formatPrice(price)}</span>
                      <span className="text-xl font-bold text-slate-900">{formatPrice(specialPrice)}</span>
                    </>
                  ) : (
                    <span className="text-xl font-bold text-slate-900">{formatPrice(price)}</span>
                  )}
                </div>

                {available ? (
                  <Status text="In Stock" icon={MdDone} bg="bg-emerald-100" color="text-emerald-800" />
                ) : (
                  <Status text="Out of Stock" icon={MdClose} bg="bg-rose-100" color="text-rose-800" />
                )}
              </div>

              {(storeName || condition) && (
                <div className="text-xs text-slate-600 mb-3">
                  {storeName && <span className="font-semibold">{storeName}</span>}
                  {storeCity && <span> · {storeCity}</span>}
                  {condition && <span> · Condition: {condition}</span>}
                </div>
              )}

              <Divider />
              <p className="text-sm text-slate-700 mt-3 leading-relaxed">{description}</p>
            </div>

            <div className="px-6 py-4 bg-slate-50 flex justify-end">
              <button
                onClick={() => setOpen(false)}
                type="button"
                className="px-4 py-2 text-sm font-semibold text-slate-700 border border-slate-300 bg-white hover:bg-slate-100 rounded-md"
              >
                Close
              </button>
            </div>
          </DialogPanel>
        </div>
      </div>
    </Dialog>
  );
}

export default ProductViewModal;
