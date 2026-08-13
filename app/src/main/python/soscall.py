from twilio.rest import Client

# Your Twilio credentials
account_sid = "TWILIO_ACCOUNT_SID_PLACEHOLDER"
auth_token = "094a5fc2f16b38f214f20fa83787a657"
client = Client(account_sid, auth_token)

# Twilio number from which the calls will be made
twilio_number = "+15515256123"

# Global variable to store active call SIDs
active_call_sids = []

def emergency_action(phone1, phone2, message):
    send_sms(phone1, phone2, message)
    call(phone1, phone2)

def emergency_stop(phone1, phone2, message):
    disconnect_call()
    send_sms(phone1, phone2, message)

def call(*phones):
    global active_call_sids
    for phone in phones:
        phone = phone.replace("-", "")
        try:
            call = client.calls.create(
                to=phone,
                from_=twilio_number,
                url="http://twimlets.com/holdmusic?Bucket=com.twilio.music.ambient"
            )
            active_call_sids.append(call.sid)
            print(f"Call initiated to {phone}, SID: {call.sid}")
        except Exception as e:
            print(f"Failed to initiate call to {phone}: {e}")

def disconnect_call():
    global active_call_sids
    for call_sid in active_call_sids:
        try:
            call = client.calls(call_sid).update(status="completed")
            print(f"Disconnected call SID: {call_sid}")
        except Exception as e:
            print(f"Failed to disconnect call SID {call_sid}: {e}")

    # Clear the list of active call SIDs
    active_call_sids = []

def send_sms(phone_number1, phone_number2, message):
    phones = [phone_number1, phone_number2]
    for phone in phones:
        phone = phone.replace("-", "")
        try:
            sms = client.messages.create(
                to=phone,
                from_=twilio_number,
                body=message
            )
            print(f"Message sent to {phone}, SID: {sms.sid}")
        except Exception as e:
            print(f"Failed to send message to {phone}: {e}")

# For debugging purposes
def print_active_calls():
    print("Active Call SIDs:", active_call_sids)
