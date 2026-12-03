import { keys, useAddresses, type Address, type AddressInput, type Place } from '@abhikitchen/api-client';
import { Button, Card, Chip, colors, Field, Notice, space, Text } from '@abhikitchen/ui-native';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { useState } from 'react';
import { StyleSheet, Switch, View } from 'react-native';
import { useCheckout } from '../../app/checkout';
import type { AppProps } from '../../app/types';
import { mapsAvailable, PinMap } from '../../components/PinMap';
import { QueryView } from '../../components/QueryView';
import { Screen } from '../../components/Screen';
import { useToast } from '../../components/Toast';
import { addressProblems, searchText, type AddressDraft } from '../../lib/address';
import { api, errorMessage, fieldErrors } from '../../services/api';
import { currentLocation, locateAddress } from '../../services/location';

export function AddressFormScreen({ route, navigation }: AppProps<'AddressForm'>) {
  const addresses = useAddresses(api);
  const id = route.params?.id;
  if (!id) return <Form done={() => navigation.goBack()} />;
  return (
    <QueryView query={addresses}>
      {(list) => <Form existing={list.find((a) => a.id === id)} done={() => navigation.goBack()} />}
    </QueryView>
  );
}

/** Where the saved point came from. One read from the typed text goes stale when the text changes. */
type Located = Place & { from: 'saved' | 'gps' | 'pin' | 'text'; text?: string };

const LABELS = ['Home', 'Work', 'Other'];

function Form({ existing, done }: { existing?: Address; done(): void }) {
  const queries = useQueryClient();
  const toast = useToast();
  const { chooseAddress } = useCheckout();
  const [draft, setDraft] = useState<AddressDraft>({
    label: existing?.label ?? 'Home',
    houseNo: existing?.houseNo ?? '',
    street: existing?.street ?? '',
    landmark: existing?.landmark ?? '',
    city: existing?.city ?? '',
    state: existing?.state ?? '',
    pincode: existing?.pincode ?? '',
  });
  const [point, setPoint] = useState<Located | null>(existing ? { latitude: existing.latitude, longitude: existing.longitude, from: 'saved' } : null);
  const [makeDefault, setMakeDefault] = useState(false);
  const [problems, setProblems] = useState<Partial<AddressDraft>>({});
  const set = (key: keyof AddressDraft) => (value: string) => setDraft((d) => ({ ...d, [key]: value }));

  const serviceable = useQuery({
    queryKey: [...keys.addresses, 'check', point?.latitude, point?.longitude],
    queryFn: () => api.addresses.check({ latitude: point!.latitude, longitude: point!.longitude }),
    enabled: !!point,
  });

  const gps = useMutation({
    mutationFn: currentLocation,
    onSuccess: (found) => {
      setPoint({ latitude: found.latitude, longitude: found.longitude, from: 'gps' });
      // Only empty boxes are filled in: what the customer typed is theirs.
      setDraft((d) => ({
        ...d,
        street: d.street || (found.street ?? ''),
        city: d.city || (found.city ?? ''),
        state: d.state || (found.state ?? ''),
        pincode: d.pincode || (found.pincode ?? ''),
      }));
    },
  });

  const find = useMutation({
    mutationFn: async () => {
      const text = searchText(draft);
      const found = await locateAddress(text);
      if (!found) throw new Error('We could not find that address. Use your current location instead.');
      const next: Located = { ...found, from: 'text', text };
      setPoint(next);
      return next;
    },
  });

  const save = useMutation({
    mutationFn: async () => {
      let at = point;
      if (!at || (at.from === 'text' && at.text !== searchText(draft))) at = await find.mutateAsync();
      const input: AddressInput = {
        label: draft.label.trim() || undefined,
        houseNo: draft.houseNo.trim(),
        street: draft.street.trim(),
        landmark: draft.landmark.trim() || undefined,
        city: draft.city.trim(),
        state: draft.state.trim(),
        pincode: draft.pincode.trim(),
        latitude: at.latitude,
        longitude: at.longitude,
        makeDefault: makeDefault || undefined,
      };
      return existing ? api.addresses.update(existing.id, input) : api.addresses.add(input);
    },
    onSuccess: async (saved) => {
      await queries.invalidateQueries({ queryKey: keys.addresses });
      if (saved.deliverable && !existing) chooseAddress(saved.id);
      toast(saved.deliverable ? 'Address saved' : 'Saved, but we do not deliver there yet');
      done();
    },
  });

  const submit = () => {
    const found = addressProblems(draft);
    setProblems(found);
    if (Object.keys(found).length === 0) save.mutate();
  };
  const server = fieldErrors(save.error);
  const error = (key: keyof AddressDraft) => problems[key] ?? server[key];
  const failed = gps.error ?? save.error;

  return (
    <Screen footer={<Button title="Save address" busy={save.isPending} onPress={submit} />}>
      <Button title="Use current location" kind="secondary" busy={gps.isPending} onPress={() => { save.reset(); find.reset(); gps.mutate(); }} />
      <View style={styles.chips}>
        {LABELS.map((label) => <Chip key={label} label={label} selected={draft.label === label} onPress={() => set('label')(label)} />)}
      </View>
      <Field label="House or flat number" value={draft.houseNo} onChangeText={set('houseNo')} maxLength={60} error={error('houseNo')} />
      <Field label="Street and area" value={draft.street} onChangeText={set('street')} maxLength={200} error={error('street')} />
      <Field label="Landmark (optional)" value={draft.landmark} onChangeText={set('landmark')} maxLength={200} error={error('landmark')} />
      <Field label="City" value={draft.city} onChangeText={set('city')} maxLength={80} error={error('city')} />
      <Field label="State" value={draft.state} onChangeText={set('state')} maxLength={80} error={error('state')} />
      <Field label="PIN code" value={draft.pincode} onChangeText={set('pincode')} keyboardType="number-pad" maxLength={6} error={error('pincode')} />

      <Card>
        <Text variant="title">Location on the map</Text>
        <Text variant="small" color={colors.textMuted}>
          {!point ? 'Not set yet. Use your current location, or find the typed address.' : mapsAvailable ? 'Drag the pin if it is not quite right.' : 'Location set.'}
        </Text>
        <Button title="Find the typed address" kind="text" busy={find.isPending} onPress={() => { save.reset(); gps.reset(); find.mutate(); }} />
        {/* Shown beside the button: the notice at the end of the form is out of view on a small screen. */}
        {find.error ? <Notice tone="stopped" text={find.error.message} /> : null}
        {point ? (
          <PinMap
            pins={[{ id: 'home', latitude: point.latitude, longitude: point.longitude, title: 'Deliver here' }]}
            onMove={(at) => setPoint({ ...at, from: 'pin' })}
          />
        ) : null}
        {point && serviceable.data ? (
          <Notice tone={serviceable.data.deliverable ? 'success' : 'stopped'} text={serviceable.data.deliverable ? 'We deliver here.' : 'This is outside our delivery area.'} />
        ) : null}
      </Card>

      {existing?.isDefault ? null : (
        <View style={styles.switch}>
          <Text style={{ flex: 1 }}>Make this my default address</Text>
          <Switch accessibilityLabel="Make this my default address" value={makeDefault} onValueChange={setMakeDefault} trackColor={{ true: colors.primary }} />
        </View>
      )}
      {failed ? <Notice tone="stopped" text={failed.name === 'ApiError' ? errorMessage(failed) : failed.message} /> : null}
    </Screen>
  );
}

const styles = StyleSheet.create({
  chips: { flexDirection: 'row', gap: space.sm },
  switch: { flexDirection: 'row', alignItems: 'center', gap: space.md, minHeight: 44 },
});
