import { keys, rupees, useDeliveryProfile, useJobs, usePastDeliveries, type DeliveryPartner, type Job } from '@abhikitchen/api-client';
import { Badge, Card, colors, Notice, QueryView, Screen, space, Text } from '@abhikitchen/ui-native';
import { useNavigation } from '@react-navigation/native';
import { useMutation, useQueryClient } from '@tanstack/react-query';
import { StyleSheet, Switch, View } from 'react-native';
import { SharingNotice } from '../../components/LocationSharing';
import { currentJob, deliveredToday, jobLabel, requests, screenFor } from '../../lib/job';
import { api, errorMessage } from '../../services/api';
import { askForLocation } from '../../services/location';

/** Screens 2 and 3: the dashboard with its online switch. */
export function DashboardScreen() {
  const profile = useDeliveryProfile(api);
  const allowed = !!profile.data && profile.data.approvalStatus === 'APPROVED' && profile.data.active;
  const jobs = useJobs(api, allowed);
  const past = usePastDeliveries(api);
  const refresh = () => {
    void profile.refetch();
    if (allowed) void jobs.refetch();
    void past.refetch();
  };
  const loaded = past.data?.pages.flatMap((page) => page.items);
  const today = loaded ? deliveredToday(loaded) : null;

  return (
    <Screen refreshing={profile.isRefetching && !profile.data} onRefresh={refresh}>
      <QueryView query={profile}>
        {(partner) => (
          <>
            <Online partner={partner} allowed={allowed} />
            {allowed ? (
              <QueryView query={jobs}>
                {(list) => <Work jobs={list} online={partner.availability === 'ONLINE'} />}
              </QueryView>
            ) : null}
            {jobs.error && jobs.data ? <Notice tone="stopped" text={errorMessage(jobs.error)} /> : null}
            <Card>
              <Text variant="label" color={colors.textMuted}>Delivered today</Text>
              <Text variant="headline">{today ?? '—'}</Text>
            </Card>
          </>
        )}
      </QueryView>
    </Screen>
  );
}

function Online({ partner, allowed }: { partner: DeliveryPartner; allowed: boolean }) {
  const queries = useQueryClient();
  const change = useMutation({
    mutationFn: async (online: boolean) => {
      // Asked here, while there is time to answer, rather than in the middle of a delivery.
      if (online) await askForLocation().catch(() => {});
      return api.delivery.setAvailability(online);
    },
    onSuccess: (saved) => {
      queries.setQueryData(keys.partner, saved);
      void queries.invalidateQueries({ queryKey: keys.jobs });
    },
  });
  const online = change.isPending ? change.variables : partner.availability === 'ONLINE';
  const blocked = !partner.active
    ? 'Your account has been deactivated. Please contact the kitchen.'
    : partner.approvalStatus === 'PENDING'
      ? 'Your account is waiting for the kitchen to approve it.'
      : partner.approvalStatus === 'DECLINED'
        ? 'Your account was not approved. Please contact the kitchen.'
        : null;
  return (
    <Card>
      <View style={styles.row}>
        <View style={{ flex: 1 }}>
          <Text variant="section">{online ? 'You are online' : 'You are offline'}</Text>
          <Text variant="small" color={colors.textMuted}>{partner.name} · {online ? 'The kitchen can send you deliveries.' : 'Go online to receive deliveries.'}</Text>
        </View>
        <Switch accessibilityLabel="Online" value={online} disabled={!allowed || change.isPending || partner.onDelivery} onValueChange={(v) => change.mutate(v)} trackColor={{ true: colors.primary }} />
      </View>
      {partner.onDelivery ? <Text variant="small" color={colors.textMuted}>Finish your delivery before going offline.</Text> : null}
      {blocked ? <Notice tone="stopped" text={blocked} /> : null}
      {change.error ? <Notice tone="stopped" text={errorMessage(change.error)} /> : null}
    </Card>
  );
}

function Work({ jobs, online }: { jobs: Job[]; online: boolean }) {
  const current = currentJob(jobs);
  const waiting = requests(jobs);
  return (
    <>
      {current ? <SharingNotice /> : null}
      {current ? <JobCard job={current} title="Current delivery" /> : null}
      {waiting.map((job) => <JobCard key={job.id} job={job} title="New delivery request" />)}
      {!jobs.length ? (
        <Card>
          <Text variant="title">No delivery right now</Text>
          <Text variant="small" color={colors.textMuted}>{online ? 'Keep the app open. New requests appear here within a few seconds.' : 'You will not be sent deliveries while offline.'}</Text>
        </Card>
      ) : null}
    </>
  );
}

function JobCard({ job, title }: { job: Job; title: string }) {
  const navigation = useNavigation();
  return (
    <Card onPress={() => navigation.navigate(screenFor(job.status) ?? 'AssignmentDetail', { id: job.id })} label={`${title}, order ${job.orderNumber}. Open`}>
      <View style={styles.row}>
        <Text variant="label" color={colors.textMuted} style={{ flex: 1 }}>{title}</Text>
        <Badge label={jobLabel(job.status)} tone="active" />
      </View>
      <Text variant="headline">{job.orderNumber}</Text>
      {job.area ? <Text color={colors.textMuted}>{job.area}</Text> : null}
      <Text variant="small" color={colors.textMuted}>
        {job.cashToCollect ? `Collect ${rupees(job.cashToCollect)} in cash` : 'Nothing to collect'}
        {job.earning ? ` · You earn ${rupees(job.earning)}` : ''}
      </Text>
      <Text variant="label" color={colors.primary}>Open</Text>
    </Card>
  );
}

const styles = StyleSheet.create({
  row: { flexDirection: 'row', alignItems: 'center', gap: space.md },
});
