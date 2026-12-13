import {
  FaBan,
  FaCheckCircle,
  FaEdit,
  FaEye,
  FaImage,
  FaTrashAlt,
} from "react-icons/fa";
import { MdOutlineEmail } from "react-icons/md";
import { formatDateTime, formatPrice } from "../../utils/formatPrice";

export const adminProductTableColumn = (
  handleEdit,
  handleDelete,
  handleImageUpload,
  handleProductView,
  handleToggleStatusOrModerate,
  isAdmin = false
) => [
  {
    disableColumnMenu: true,
    sortable: false,
    field: "publicId",
    headerName: "Listing ID",
    minWidth: 110,
    headerAlign: "center",
    align: "center",
    headerClassName: "text-slate-800 font-semibold border",
    cellClassName: "text-slate-700 font-mono text-xs border",
  },
  {
    disableColumnMenu: true,
    field: "productName",
    headerName: "Product Name",
    minWidth: 220,
    flex: 1,
    sortable: false,
    headerAlign: "left",
    headerClassName: "text-slate-800 font-semibold border",
    cellClassName: "text-slate-800 font-medium border",
  },
  ...(isAdmin
    ? [
        {
          disableColumnMenu: true,
          field: "storeName",
          headerName: "Store",
          minWidth: 150,
          sortable: false,
          headerClassName: "text-slate-800 font-semibold border",
          cellClassName: "text-slate-700 text-xs border",
        },
      ]
    : []),
  {
    disableColumnMenu: true,
    field: "condition",
    headerName: "Condition",
    minWidth: 110,
    headerAlign: "center",
    align: "center",
    sortable: false,
    headerClassName: "text-slate-800 font-semibold border",
    cellClassName: "text-slate-700 text-xs border",
  },
  {
    disableColumnMenu: true,
    field: "price",
    headerName: "List Price",
    minWidth: 130,
    headerAlign: "right",
    align: "right",
    headerClassName: "text-slate-800 font-semibold border",
    cellClassName: "text-slate-700 border",
    renderCell: (params) => <span>{formatPrice(params.value)}</span>,
  },
  {
    disableColumnMenu: true,
    field: "specialPrice",
    headerName: "Sale Price",
    minWidth: 130,
    headerAlign: "right",
    align: "right",
    headerClassName: "text-slate-800 font-semibold border",
    cellClassName: "text-emerald-800 font-semibold border",
    renderCell: (params) => <span>{formatPrice(params.value)}</span>,
  },
  {
    disableColumnMenu: true,
    field: "quantity",
    headerName: "Stock",
    minWidth: 85,
    headerAlign: "center",
    align: "center",
    headerClassName: "text-slate-800 font-semibold border",
    cellClassName: "text-slate-700 font-semibold border",
  },
  {
    disableColumnMenu: true,
    field: "active",
    headerName: "Status",
    minWidth: 115,
    headerAlign: "center",
    align: "center",
    sortable: false,
    headerClassName: "text-slate-800 font-semibold border",
    cellClassName: "border",
    renderCell: (params) => {
      const isActive = params.row.active !== false;
      return (
        <span
          title={params.row.moderationReason || ""}
          className={`inline-flex items-center px-2.5 py-0.5 rounded-full text-xs font-semibold ${
            isActive ? "bg-emerald-100 text-emerald-800" : "bg-rose-100 text-rose-800"
          }`}
        >
          {isActive ? "Active" : "Inactive"}
        </span>
      );
    },
  },
  {
    field: "action",
    headerName: "Actions",
    headerAlign: "center",
    headerClassName: "text-slate-800 font-semibold",
    cellClassName: "text-slate-700",
    sortable: false,
    minWidth: 340,
    renderCell: (params) => {
      const isActive = params.row.active !== false;
      return (
        <div className="flex justify-center items-center gap-1.5 h-full">
          <button
            onClick={() => handleImageUpload(params.row)}
            title="Upload image"
            className="flex items-center bg-[#0F766E] hover:bg-[#0d655e] text-white px-2.5 h-8 rounded text-xs font-medium cursor-pointer"
          >
            <FaImage className="mr-1" />
            Image
          </button>
          <button
            onClick={() => handleEdit(params.row)}
            title="Edit listing"
            className="flex items-center bg-[#0F2942] hover:bg-slate-800 text-white px-2.5 h-8 rounded text-xs font-medium cursor-pointer"
          >
            <FaEdit className="mr-1" />
            Edit
          </button>
          {handleToggleStatusOrModerate && (
            <button
              onClick={() => handleToggleStatusOrModerate(params.row)}
              title={isAdmin ? "Moderate listing" : "Toggle active"}
              className={`flex items-center px-2.5 h-8 rounded text-xs font-medium text-white cursor-pointer ${
                isActive ? "bg-amber-600 hover:bg-amber-700" : "bg-emerald-600 hover:bg-emerald-700"
              }`}
            >
              {isActive ? <FaBan className="mr-1" /> : <FaCheckCircle className="mr-1" />}
              {isAdmin ? "Moderate" : isActive ? "Pause" : "Activate"}
            </button>
          )}
          <button
            onClick={() => handleDelete(params.row)}
            title="Delete or deactivate"
            className="flex items-center bg-rose-600 hover:bg-rose-700 text-white px-2.5 h-8 rounded text-xs font-medium cursor-pointer"
          >
            <FaTrashAlt />
          </button>
          <button
            onClick={() => handleProductView(params.row)}
            title="Quick view"
            className="flex items-center bg-slate-700 hover:bg-slate-800 text-white px-2.5 h-8 rounded text-xs font-medium cursor-pointer"
          >
            <FaEye />
          </button>
        </div>
      );
    },
  },
];

const orderStatusBadgeClass = (status) => {
  switch (status) {
    case "COMPLETED":
      return "bg-emerald-100 text-emerald-800";
    case "PLACED":
      return "bg-blue-100 text-blue-800";
    case "PENDING_PAYMENT":
      return "bg-amber-100 text-amber-800";
    case "CANCELLED":
      return "bg-rose-100 text-rose-800";
    default:
      return "bg-slate-100 text-slate-700";
  }
};

export const adminOrderTableColumn = (handleEdit) => [
  {
    sortable: false,
    disableColumnMenu: true,
    field: "id",
    headerName: "Order ID",
    minWidth: 120,
    headerAlign: "center",
    align: "center",
    headerClassName: "text-slate-800 font-semibold border",
    cellClassName: "text-slate-800 font-mono text-xs font-semibold border",
  },
  {
    disableColumnMenu: true,
    field: "customerEmail",
    headerName: "Buyer",
    minWidth: 210,
    flex: 1,
    sortable: false,
    headerClassName: "text-slate-800 font-semibold border",
    cellClassName: "text-slate-700 text-xs border",
  },
  {
    disableColumnMenu: true,
    field: "totalAmount",
    headerName: "Total (PKR)",
    minWidth: 145,
    headerAlign: "right",
    align: "right",
    sortable: true,
    headerClassName: "text-slate-800 font-semibold border",
    cellClassName: "text-slate-800 font-semibold border",
    renderCell: (params) => <span>{formatPrice(params.value)}</span>,
  },
  {
    disableColumnMenu: true,
    field: "paymentInfo",
    headerName: "Payment",
    minWidth: 150,
    sortable: false,
    headerClassName: "text-slate-800 font-semibold border",
    cellClassName: "text-slate-700 text-xs border",
  },
  {
    disableColumnMenu: true,
    field: "status",
    headerName: "Status",
    minWidth: 155,
    headerAlign: "center",
    align: "center",
    sortable: false,
    headerClassName: "text-slate-800 font-semibold border",
    cellClassName: "border",
    renderCell: (params) => (
      <span className={`px-2.5 py-0.5 rounded-full text-xs font-semibold ${orderStatusBadgeClass(params.value)}`}>
        {params.value}
      </span>
    ),
  },
  {
    disableColumnMenu: true,
    field: "itemsSummary",
    headerName: "Items",
    minWidth: 170,
    sortable: false,
    headerClassName: "text-slate-800 font-semibold border",
    cellClassName: "text-slate-600 text-xs border",
  },
  {
    disableColumnMenu: true,
    field: "date",
    headerName: "Placed At",
    minWidth: 165,
    sortable: false,
    headerClassName: "text-slate-800 font-semibold border",
    cellClassName: "text-slate-600 text-xs border",
    renderCell: (params) => <span>{formatDateTime(params.value)}</span>,
  },
  {
    field: "action",
    headerName: "Action",
    headerAlign: "center",
    sortable: false,
    minWidth: 135,
    headerClassName: "text-slate-800 font-semibold",
    renderCell: (params) => (
      <div className="flex justify-center items-center h-full">
        <button
          onClick={() => handleEdit(params.row)}
          className="flex items-center bg-[#0F2942] hover:bg-slate-800 text-white px-3 h-8 rounded text-xs font-medium cursor-pointer"
        >
          <FaEdit className="mr-1.5" />
          Manage
        </button>
      </div>
    ),
  },
];

export const sellerOrderTableColumn = (handleEdit) => [
  {
    sortable: false,
    disableColumnMenu: true,
    field: "id",
    headerName: "Order ID",
    minWidth: 120,
    headerAlign: "center",
    align: "center",
    headerClassName: "text-slate-800 font-semibold border",
    cellClassName: "text-slate-800 font-mono text-xs font-semibold border",
  },
  {
    disableColumnMenu: true,
    field: "shippingDestination",
    headerName: "Recipient / City",
    minWidth: 200,
    flex: 1,
    sortable: false,
    headerClassName: "text-slate-800 font-semibold border",
    cellClassName: "text-slate-700 text-xs border",
  },
  {
    disableColumnMenu: true,
    field: "sellerSubtotal",
    headerName: "Store Subtotal",
    minWidth: 150,
    headerAlign: "right",
    align: "right",
    sortable: false,
    headerClassName: "text-slate-800 font-semibold border",
    cellClassName: "text-emerald-800 font-semibold border",
    renderCell: (params) => <span>{formatPrice(params.value)}</span>,
  },
  {
    disableColumnMenu: true,
    field: "status",
    headerName: "Order Status",
    minWidth: 155,
    headerAlign: "center",
    align: "center",
    sortable: false,
    headerClassName: "text-slate-800 font-semibold border",
    cellClassName: "border",
    renderCell: (params) => (
      <span className={`px-2.5 py-0.5 rounded-full text-xs font-semibold ${orderStatusBadgeClass(params.value)}`}>
        {params.value}
      </span>
    ),
  },
  {
    disableColumnMenu: true,
    field: "itemsSummary",
    headerName: "My Items",
    minWidth: 190,
    sortable: false,
    headerClassName: "text-slate-800 font-semibold border",
    cellClassName: "text-slate-600 text-xs border",
  },
  {
    disableColumnMenu: true,
    field: "date",
    headerName: "Placed At",
    minWidth: 165,
    sortable: false,
    headerClassName: "text-slate-800 font-semibold border",
    cellClassName: "text-slate-600 text-xs border",
    renderCell: (params) => <span>{formatDateTime(params.value)}</span>,
  },
  {
    field: "action",
    headerName: "Fulfilment",
    headerAlign: "center",
    sortable: false,
    minWidth: 145,
    headerClassName: "text-slate-800 font-semibold",
    renderCell: (params) => (
      <div className="flex justify-center items-center h-full">
        <button
          onClick={() => handleEdit(params.row)}
          className="flex items-center bg-[#0F766E] hover:bg-[#0d655e] text-white px-3 h-8 rounded text-xs font-medium cursor-pointer"
        >
          <FaEdit className="mr-1.5" />
          Fulfil Items
        </button>
      </div>
    ),
  },
];

export const categoryTableColumns = (handleEdit, handleDelete) => [
  {
    sortable: false,
    disableColumnMenu: true,
    field: "id",
    headerName: "Category ID",
    minWidth: 130,
    headerAlign: "center",
    align: "center",
    headerClassName: "text-slate-800 font-semibold border",
    cellClassName: "text-slate-700 font-mono text-xs border",
  },
  {
    disableColumnMenu: true,
    field: "categoryName",
    headerName: "Category Name",
    minWidth: 280,
    flex: 1,
    sortable: false,
    headerClassName: "text-slate-800 font-semibold border",
    cellClassName: "text-slate-800 font-medium border",
  },
  {
    field: "action",
    headerName: "Actions",
    headerAlign: "center",
    sortable: false,
    minWidth: 220,
    headerClassName: "text-slate-800 font-semibold",
    renderCell: (params) => (
      <div className="flex justify-center items-center gap-2 h-full">
        <button
          onClick={() => handleEdit(params.row)}
          className="flex items-center bg-[#0F2942] hover:bg-slate-800 text-white px-3 h-8 rounded text-xs font-medium cursor-pointer"
        >
          <FaEdit className="mr-1.5" />
          Edit
        </button>
        <button
          onClick={() => handleDelete(params.row)}
          className="flex items-center bg-rose-600 hover:bg-rose-700 text-white px-3 h-8 rounded text-xs font-medium cursor-pointer"
        >
          <FaTrashAlt className="mr-1.5" />
          Delete
        </button>
      </div>
    ),
  },
];

export const sellerTableColumns = [
  {
    disableColumnMenu: true,
    field: "storeId",
    headerName: "Store ID",
    minWidth: 110,
    headerAlign: "center",
    align: "center",
    headerClassName: "text-slate-800 font-semibold border",
    cellClassName: "text-[#0F766E] font-mono text-xs font-bold border",
  },
  {
    disableColumnMenu: true,
    field: "storeName",
    headerName: "Store Name",
    minWidth: 200,
    flex: 1,
    sortable: false,
    headerClassName: "text-slate-800 font-semibold border",
    cellClassName: "text-slate-800 font-semibold border",
  },
  {
    disableColumnMenu: true,
    field: "username",
    headerName: "Username",
    minWidth: 140,
    sortable: false,
    headerClassName: "text-slate-800 font-semibold border",
    cellClassName: "text-slate-700 border",
  },
  {
    disableColumnMenu: true,
    field: "email",
    headerName: "Email",
    minWidth: 230,
    sortable: false,
    headerClassName: "text-slate-800 font-semibold border",
    cellClassName: "text-slate-700 text-xs border",
    renderCell: (params) => (
      <div className="flex items-center gap-1.5">
        <MdOutlineEmail className="text-slate-500 text-base shrink-0" />
        <span className="truncate">{params?.row?.email}</span>
      </div>
    ),
  },
  {
    disableColumnMenu: true,
    field: "storeCity",
    headerName: "City",
    minWidth: 120,
    sortable: false,
    headerClassName: "text-slate-800 font-semibold border",
    cellClassName: "text-slate-700 text-xs border",
  },
  {
    disableColumnMenu: true,
    field: "active",
    headerName: "Status",
    minWidth: 100,
    headerAlign: "center",
    align: "center",
    sortable: false,
    headerClassName: "text-slate-800 font-semibold border",
    cellClassName: "border",
    renderCell: (params) => (
      <span
        className={`px-2 py-0.5 rounded-full text-xs font-semibold ${
          params.row.active !== false ? "bg-emerald-100 text-emerald-800" : "bg-rose-100 text-rose-800"
        }`}
      >
        {params.row.active !== false ? "Active" : "Disabled"}
      </span>
    ),
  },
];
