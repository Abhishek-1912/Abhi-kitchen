import { keys, useAddresses, type Address } from '@abhikitchen/api-client';
import { Badge, Button, Card, EmptyState, space, Text, useConfirm } from '@abhikitchen/ui-native';
import { useMutation, useQueryClient } from '@tanstack/react-query';
import { StyleSheet, View } from 'react-native';
import { useCheckout, useDeliveryAddress } from '../../app/checkout';
import type { AppProps } from '../../app/types';
import { AddressText } from '../../components/AddressText';
import { QueryView } from '../../components/QueryView';
import { Screen } from '../../components/Screen';
import { api, errorMessage } from '../../services/api';

/** Screen 9: the saved addresses, and choosing where this order goes. */
export function AddressListScreen({ route, navigation }: AppProps<'Addresses'>) {
  const addresses = useAddresses(api);
  const selecting = route.params?.select ?? false;
  return (
    <Screen
      refreshing={addresses.isRefetching}
      onRefresh={() => void addresses.refetch()}
      footer={<Button title="Add a new address" onPress={() => navigation.navigate('AddressForm')} />}
    >
      <QueryView query={addresses}>
        {(list) =>
          list.length === 0 ? (
            <EmptyState title="No saved addresses" message="Add one so we know where to bring your food." />
          ) : (
            <>{list.map((a) => <Row key={a.id} address={a} selecting={selecting} edit={() => navigation.navigate('AddressForm', { id: a.id })} done={() => navigation.goBack()} />)}</>
          )
        }
      </QueryView>
    </Screen>
  );
}

function Row({ address, selecting, edit, done }: { address: Address; selecting: boolean; edit(): void; done(): void }) {
  const queries = useQueryClient();
  const confirm = useConfirm();
  const { chooseAddress } = useCheckout();
  const chosen = useDeliveryAddress().address?.id === address.id;
  const refresh = () => queries.invalidateQueries({ queryKey: keys.addresses });
  const makeDefault = useMutation({ mutationFn: () => api.addresses.makeDefault(address.id), onSuccess: refresh });
  const remove = useMutation({ mutationFn: () => api.addresses.remove(address.id), onSuccess: refresh });
  const failed = makeDefault.error ?? remove.error;
  const name = address.label ?? address.houseNo;
  const ask = async () => {
    if (await confirm({ title: `Delete ${name}?`, message: 'Past orders keep their own copy of the address.', confirm: 'Delete address', destructive: true })) remove.mutate();
  };

  return (
    <Card>
      <View style={styles.badges}>
        <Text variant="title">{address.label ?? 'Address'}</Text>
        {address.isDefault ? <Badge label="Default" /> : null}
        {selecting && chosen ? <Badge label="Selected" tone="success" /> : null}
        {address.deliverable ? null : <Badge label="Outside delivery area" tone="stopped" />}
      </View>
      <AddressText address={address} />
      {failed ? <Text variant="small">{errorMessage(failed)}</Text> : null}
      {selecting ? (
        <Button title="Deliver here" kind="secondary" compact disabled={!address.deliverable} accessibilityLabel={`Deliver to ${name}`} onPress={() => { chooseAddress(address.id); done(); }} />
      ) : null}
      <View style={styles.actions}>
        <Button title="Edit" kind="text" accessibilityLabel={`Edit ${name}`} onPress={edit} />
        <Button title="Delete" kind="text" accessibilityLabel={`Delete ${name}`} busy={remove.isPending} onPress={() => void ask()} />
        {address.isDefault ? null : <Button title="Make default" kind="text" accessibilityLabel={`Make ${name} the default`} busy={makeDefault.isPending} onPress={() => makeDefault.mutate()} />}
      </View>
    </Card>
  );
}

const styles = StyleSheet.create({
  badges: { flexDirection: 'row', flexWrap: 'wrap', alignItems: 'center', gap: space.sm },
  actions: { flexDirection: 'row', flexWrap: 'wrap' },
});
