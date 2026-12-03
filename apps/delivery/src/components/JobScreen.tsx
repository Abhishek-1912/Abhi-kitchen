import { keys, rupees, useJob, type ApiClient, type AssignmentStatus, type Job } from '@abhikitchen/api-client';
import { Button, EmptyState, QueryView } from '@abhikitchen/ui-native';
import { StackActions, useIsFocused, useNavigation } from '@react-navigation/native';
import { useMutation, useQueryClient } from '@tanstack/react-query';
import { useEffect, type ReactNode } from 'react';
import { Linking } from 'react-native';
import { jobLabel, screenFor } from '../lib/job';
import { api } from '../services/api';

/**
 * Shows one delivery while it is at a step this screen is for. When it moves on, whether by this partner
 * or by the kitchen, the right screen takes its place.
 */
export function JobScreen({ id, steps, children }: { id: string; steps: AssignmentStatus[]; children(job: Job): ReactNode }) {
  const query = useJob(api, id);
  const navigation = useNavigation();
  const focused = useIsFocused();
  const status = query.data?.status;
  const next = status && !steps.includes(status) ? screenFor(status) : null;
  useEffect(() => {
    if (focused && next) navigation.dispatch(StackActions.replace(next, { id }));
  }, [focused, next, id, navigation]);

  return (
    <QueryView query={query}>
      {(job) => {
        if (steps.includes(job.status)) return children(job);
        if (screenFor(job.status)) return null;
        return (
          <EmptyState
            title={`${job.orderNumber}: ${jobLabel(job.status)}`}
            message={job.status === 'DELIVERED' ? (job.earning ? `Your earning for this delivery: ${rupees(job.earning)}` : 'The order is complete.') : 'This delivery is over. There is nothing more to do for it.'}
            action="Back to dashboard"
            onAction={() => navigation.dispatch(StackActions.popTo('Tabs', { screen: 'Dashboard' }))}
          />
        );
      }}
    </QueryView>
  );
}

/** One step taken on a delivery. The server's answer replaces what is on screen. */
export function useJobStep<V = void>(step: (client: ApiClient, variables: V) => Promise<Job | void>) {
  const queries = useQueryClient();
  const refresh = () => {
    void queries.invalidateQueries({ queryKey: keys.jobs });
    void queries.invalidateQueries({ queryKey: keys.partner });
    void queries.invalidateQueries({ queryKey: keys.pastDeliveries });
  };
  return useMutation({
    mutationFn: (variables: V) => step(api, variables),
    onSuccess: (job) => {
      if (job) queries.setQueryData(keys.job(job.id), job);
      refresh();
    },
    // A refusal usually means the delivery has changed, so ask again.
    onError: refresh,
  });
}

export function CallKitchen({ job }: { job: Job }) {
  const phone = job.pickup?.supportPhone;
  return phone ? <Button title="Call the kitchen" kind="text" onPress={() => void Linking.openURL(`tel:${phone}`)} /> : null;
}
