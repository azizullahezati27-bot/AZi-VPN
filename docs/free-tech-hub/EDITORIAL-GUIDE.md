# AZi VPN Free Technology Hub

This directory is a public information resource and is separate from the VPN tunnel client.

## Listing publication rules

A listing may be published as verified only after an editor checks all of the following on the provider's official website:

- Exact product or offer name and canonical HTTPS URL.
- What is free, including usage limits and duration.
- Eligibility and country/region restrictions.
- Whether a payment method is required.
- Whether a free trial automatically renews or converts to a paid plan.
- Claim steps and any required account verification.
- Stated expiry date, or an explicit note that no expiry is published.
- Date the editor checked the terms.

Do not infer that an offer is free from a blog post, social post, search snippet, referral page or old screenshot. Do not publish shortened links, executable downloads from third parties, cracked software, credential requests, or offers that require disabling device security.

## Listing data shape

The starter page uses a local JavaScript array in `index.html`. Each approved record should contain:

```js
{
  category: "ai", // ai | cloud | software | vpn | privacy
  title: "Provider and offer name",
  summary: "Accurate description, limits and eligibility.",
  checked: "YYYY-MM-DD",
  expires: "YYYY-MM-DD or Not stated",
  url: "https://official-provider.example/offer"
}
```

Only add records after the editorial checks above. Keep summaries factual and do not imply AZi is affiliated with a provider.

## Current state

The page is a responsive static front-end starter. It contains category filters and search, but no live offer feed, CMS, scheduled verification, user accounts, or automated expiry service yet. The initial list is intentionally empty so the site does not advertise unverified offers.
