import { keys } from '@abhikitchen/api-client';
import { useConfirm } from '@abhikitchen/ui-native';
import { useNavigation } from '@react-navigation/native';
import { useMutation, useQueryClient } from '@tanstack/react-query';
import { useToast } from '../components/Toast';
import { api, errorMessage } from '../services/api';

/** Puts an earlier order back into the cart at today's prices, and says what could not be added (PRD 5.7). */
export function useReorder() {
  const queries = useQueryClient();
  const navigation = useNavigation();
  const confirm = useConfirm();
  const toast = useToast();
  return useMutation({
    mutationFn: (orderId: string) => api.orders.reorder(orderId),
    onSuccess: async ({ cart, skipped }) => {
      queries.setQueryData(keys.cart, cart);
      if (skipped.length) {
        const open = await confirm({ title: 'Some dishes were left out', message: skipped.join('\n'), confirm: 'View cart', cancel: 'Close' });
        if (!open) return;
      }
      navigation.navigate('Cart');
    },
    onError: (error) => toast(errorMessage(error)),
  });
}
