import type { Page } from '@abhikitchen/api-client';
import type { InfiniteData, UseInfiniteQueryResult } from '@tanstack/react-query';
import type { ReactElement } from 'react';
import { ActivityIndicator, FlatList, RefreshControl } from 'react-native';
import { Button } from './controls';
import { QueryView } from './QueryView';
import { colors, space } from './theme';

interface Props<T extends { id: string }> {
  query: UseInfiniteQueryResult<InfiniteData<Page<T>>>;
  render(item: T): ReactElement;
  empty: ReactElement;
  header?: ReactElement;
}

export function PagedList<T extends { id: string }>({ query, render, empty, header }: Props<T>) {
  return (
    <QueryView query={query}>
      {(data) => (
        <FlatList
          data={data.pages.flatMap((page) => page.items)}
          keyExtractor={(item) => item.id}
          renderItem={({ item }) => render(item)}
          contentContainerStyle={{ padding: space.md, gap: space.md, flexGrow: 1 }}
          keyboardShouldPersistTaps="handled"
          ListHeaderComponent={header}
          ListEmptyComponent={empty}
          ListFooterComponent={
            query.isFetchingNextPage ? (
              <ActivityIndicator color={colors.primary} />
            ) : query.isFetchNextPageError ? (
              <Button title="Load more" kind="text" onPress={() => void query.fetchNextPage()} />
            ) : undefined
          }
          onEndReached={() => {
            if (query.hasNextPage && !query.isFetching && !query.isFetchNextPageError) void query.fetchNextPage();
          }}
          refreshControl={<RefreshControl refreshing={query.isRefetching && !query.isFetchingNextPage} onRefresh={() => void query.refetch()} tintColor={colors.primary} />}
        />
      )}
    </QueryView>
  );
}
