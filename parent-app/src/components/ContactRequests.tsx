// SPDX-License-Identifier: Apache-2.0
//
// App and contact requests from the child phone. The web dashboard already shows these;
// the parent app used to list address-book suggestions only, so a "Propose a contact"
// never appeared here.
import { type Decision, outcomeKey, outcomeOf } from "@plainphone/shared/approval-state";
import { useFocusEffect } from "expo-router";
import { useCallback, useRef, useState } from "react";
import { ApiError, client, unwrap } from "../api/client";
import type { ChangeResult, PhoneRequest } from "../api/models";
import { useI18n } from "../i18n/I18n";
import { useLiveRefresh } from "../lib/live";
import { space } from "../lib/theme";
import { ItemRow } from "./parts";
import { usePhone } from "./PhoneContext";
import { View } from "react-native";
import { Button, errorMessage, Field, Row, Stack as VStack, Text, useLoad } from "./ui";

export function ContactRequests() {
  const { t } = useI18n();
  const { phone, run, notify, reloadPhone } = usePhone();
  const res = useLoad(
    () =>
      unwrap<{ requests: PhoneRequest[]; recent?: PhoneRequest[] }>(
        client.GET("/phones/{pid}/requests", { params: { path: { pid: phone.id } } }),
      ).catch(() => ({ requests: [] as PhoneRequest[], recent: [] as PhoneRequest[] })),
    [phone.id],
  );
  const { reload } = res;
  const [busy, setBusy] = useState<string | null>(null);
  const [names, setNames] = useState<Record<string, string>>({});
  const firstFocus = useRef(true);

  useFocusEffect(useCallback(() => {
    if (firstFocus.current) firstFocus.current = false;
    else void reload();
  }, [reload]));
  useLiveRefresh(["request.created", "request.answered"], phone.id, res.reloadQuiet, 0);

  const requests = res.data?.requests ?? [];
  const recent = res.data?.recent ?? [];

  function alreadyAnswered(err: unknown, decision: Decision): boolean {
    if (!(err instanceof ApiError) || err.status !== 409) return false;
    const outcome = outcomeOf(err.data);
    if (!outcome) return false;
    notify({ tone: "success", text: t(outcomeKey(outcome, decision)) });
    return true;
  }

  async function approve(r: PhoneRequest) {
    setBusy(r.id);
    const name = names[r.id]?.trim();
    const body = r.kind === "contact" && name && name !== r.name ? { name } : {};
    try {
      await run(
        () =>
          unwrap<ChangeResult>(
            client.POST("/phones/{pid}/requests/{rid}/approve", {
              params: { path: { pid: phone.id, rid: r.id } },
              body,
            }),
          ),
        t("requests.approved"),
      );
    } catch (err) {
      if (!alreadyAnswered(err, "approve")) notify({ tone: "error", text: errorMessage(err, t) });
    } finally {
      setBusy(null);
    }
    await Promise.all([reload(), reloadPhone()]).catch(() => undefined);
  }

  async function reject(r: PhoneRequest) {
    setBusy(r.id);
    try {
      await unwrap(
        client.POST("/phones/{pid}/requests/{rid}/reject", {
          params: { path: { pid: phone.id, rid: r.id } },
        }),
      );
      notify({ tone: "success", text: t("requests.rejected") });
    } catch (err) {
      if (!alreadyAnswered(err, "reject")) notify({ tone: "error", text: errorMessage(err, t) });
    }
    setBusy(null);
    await Promise.all([reload(), reloadPhone()]).catch(() => undefined);
  }

  if (requests.length === 0 && recent.length === 0) return null;
  return (
    <View testID="contact-requests">
    <VStack gap={space.sm}>
      {requests.length > 0 ? (
        <>
          <Text variant="heading">{t("requests.title", { name: phone.name })}</Text>
          {requests.map((r) => (
            <ItemRow
              key={r.id}
              testID={`request-${r.id}`}
              title={r.kind === "app" ? (r.appLabel ?? r.packageName ?? "") : (r.name ?? r.number ?? "")}
              meta={r.kind === "app" ? t("requests.app") : t("requests.contactName", { number: r.number ?? "" })}
            >
              {r.kind === "contact" ? (
                <Field
                  label={t("requests.contactName", { number: r.number ?? "" })}
                  value={names[r.id] ?? r.name ?? ""}
                  onChangeText={(value) => setNames((n) => ({ ...n, [r.id]: value }))}
                  maxLength={60}
                  autoComplete="off"
                />
              ) : null}
              <Row>
                <Button
                  testID={`request-${r.id}-approve`}
                  title={t("requests.approve")}
                  disabled={busy !== null}
                  busy={busy === r.id}
                  onPress={() => void approve(r)}
                />
                <Button
                  testID={`request-${r.id}-reject`}
                  kind="secondary"
                  title={t("requests.reject")}
                  disabled={busy !== null}
                  onPress={() => void reject(r)}
                />
              </Row>
            </ItemRow>
          ))}
        </>
      ) : null}
      {recent.length > 0 ? (
        <>
          <Text variant="heading">{t("requests.recentTitle")}</Text>
          {recent.map((r) => (
            <ItemRow
              key={r.id}
              testID={`request-recent-${r.id}`}
              title={r.kind === "app" ? (r.appLabel ?? r.packageName ?? "") : (r.name ?? r.number ?? "")}
              meta={
                r.status === "rejected"
                  ? t("requests.tagRejected")
                  : r.decidedVia === "phone"
                    ? t("requests.tagOnPhone")
                    : t("requests.tagApproved")
              }
            />
          ))}
        </>
      ) : null}
    </VStack>
    </View>
  );
}
