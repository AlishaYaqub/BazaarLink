import {
  FaBoxOpen,
  FaClipboardList,
  FaCreditCard,
  FaHandshake,
  FaHome,
  FaShoppingCart,
  FaStore,
  FaThList,
  FaUserCog,
  FaUsers,
} from "react-icons/fa";

export const bannerLists = [
  {
    id: 1,
    tag: "PAKISTAN C2C MARKETPLACE",
    title: "Buy & Sell Directly Across Pakistan",
    subtitle: "Trusted Local Sellers, Verified PKR Pricing",
    description:
      "Discover electronics, laptops, crafts, fashion, and home essentials from individual sellers in Lahore, Karachi, Islamabad, and beyond.",
    cta: "Browse Marketplace",
    link: "/products",
  },
  {
    id: 2,
    tag: "DIRECT C2C NEGOTIATION",
    title: "Make Price Offers & Save",
    subtitle: "Listing -> Offer -> Acceptance -> Delivery",
    description:
      "Send a fair price offer on eligible items, negotiate directly with sellers, and check out securely with Cash on Delivery or Card Sandbox.",
    cta: "Explore Deals",
    link: "/products",
  },
  {
    id: 3,
    tag: "MULTI-STORE CHECKOUT",
    title: "Order From Multiple Sellers in One Cart",
    subtitle: "Atomic Stock Protection & Item Tracking",
    description:
      "Each seller ships their own items independently while you track every item from Pending to Delivered.",
    cta: "Start Shopping",
    link: "/products",
  },
];

export const PAKISTAN_CATEGORIES = [
  "Mobile Phones",
  "Laptops",
  "Electronics",
  "Home Appliances",
  "Furniture",
  "Clothing",
  "Shoes",
  "Accessories",
  "Books",
  "Sports Equipment",
];

export const adminNavigation = [
  { name: "Overview", href: "/admin", icon: FaHome },
  { name: "Orders", href: "/admin/orders", icon: FaShoppingCart },
  { name: "Payments", href: "/admin/payments", icon: FaCreditCard },
  { name: "Products Moderation", href: "/admin/products", icon: FaBoxOpen },
  { name: "Categories", href: "/admin/categories", icon: FaThList },
  { name: "Sellers", href: "/admin/sellers", icon: FaStore },
  { name: "Users", href: "/admin/users", icon: FaUsers },
  { name: "Audit Logs", href: "/admin/audit-logs", icon: FaClipboardList },
];

export const sellerNavigation = [
  { name: "Store Overview", href: "/seller", icon: FaHome },
  { name: "My Listings", href: "/seller/products", icon: FaBoxOpen },
  { name: "Store Orders", href: "/seller/orders", icon: FaShoppingCart },
  { name: "Buyer Offers", href: "/seller/offers", icon: FaHandshake },
  { name: "Store Profile", href: "/seller/profile", icon: FaUserCog },
];
