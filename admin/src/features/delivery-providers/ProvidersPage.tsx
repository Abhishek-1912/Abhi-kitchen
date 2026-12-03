import { Empty, PageHeader } from '../../components/ui';

/** Screen 10. Third-party delivery stays switched off until a provider is signed (PRD 7). */
export function ProvidersPage() {
  return (
    <>
      <PageHeader title="Third-party delivery" />
      <Empty title="No provider connected" message="Orders are delivered by your own partners. There is nothing to configure until a delivery provider is signed up." />
    </>
  );
}
