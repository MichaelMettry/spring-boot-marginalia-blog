import { useCallback, useEffect, useState, type DependencyList } from "react";
import { toApiError, type ApiError } from "../services/apiService";

interface AsyncState<T> {
  data: T | null;
  error: ApiError | null;
  loading: boolean;
}

/**
 * Loads data when the dependencies change and ignores answers that arrive after a newer request started.
 * {@code setData} lets a page apply the result of an action (say, a workflow transition) without refetching.
 */
export function useAsyncData<T>(loader: () => Promise<T>, deps: DependencyList) {
  const [state, setState] = useState<AsyncState<T>>({ data: null, error: null, loading: true });
  const [reloadKey, setReloadKey] = useState(0);

  useEffect(() => {
    let canceled = false;
    setState((previous) => ({ ...previous, loading: true, error: null }));
    loader()
      .then((data) => {
        if (!canceled) setState({ data, error: null, loading: false });
      })
      .catch((error: unknown) => {
        if (!canceled) setState({ data: null, error: toApiError(error), loading: false });
      });
    return () => {
      canceled = true;
    };
    // The caller owns the dependency list; the loader itself is recreated on every render.
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [...deps, reloadKey]);

  const reload = useCallback(() => setReloadKey((key) => key + 1), []);
  const setData = useCallback((data: T) => setState({ data, error: null, loading: false }), []);

  return { ...state, reload, setData };
}
